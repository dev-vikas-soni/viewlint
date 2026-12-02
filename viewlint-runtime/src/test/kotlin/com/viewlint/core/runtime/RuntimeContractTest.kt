package com.viewlint.core.runtime

import com.viewlint.core.validation.AdaptiveScenario
import com.viewlint.core.validation.AdaptiveScenarioSpec
import com.viewlint.core.validation.PlannedAdaptiveScenario
import com.viewlint.core.validation.ScenarioTag
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class RuntimeContractTest {
    @Test fun lifecycleTransitionMatrixRejectsEveryTerminalTransition() {
        ExecutionState.values().forEach { from ->
            ExecutionState.values().forEach { to ->
                val expected = when (from) {
                    ExecutionState.QUEUED -> to in setOf(ExecutionState.PREPARING, ExecutionState.SKIPPED, ExecutionState.TIMED_OUT, ExecutionState.CANCELLED, ExecutionState.UNSUPPORTED)
                    ExecutionState.PREPARING -> to in setOf(ExecutionState.RUNNING, ExecutionState.FAILED, ExecutionState.SKIPPED, ExecutionState.TIMED_OUT, ExecutionState.CANCELLED, ExecutionState.UNSUPPORTED)
                    ExecutionState.RUNNING -> to in setOf(ExecutionState.PASSED, ExecutionState.FAILED, ExecutionState.TIMED_OUT, ExecutionState.CANCELLED)
                    else -> false
                }
                assertEquals("$from -> $to", expected, ExecutionTransitions.canTransition(from, to))
            }
        }
    }

    @Test fun stateMachineAdvancesOnlyThroughLegalTransitions() {
        val machine = ExecutionStateMachine()
        machine.transition(ExecutionState.PREPARING)
        machine.transition(ExecutionState.RUNNING)
        machine.transition(ExecutionState.PASSED)
        assertEquals(ExecutionState.PASSED, machine.state)
        assertInvalid { machine.transition(ExecutionState.FAILED) }
    }

    @Test fun capabilitiesPreserveUnknownSeparatelyFromUnsupported() {
        assertEquals(CapabilitySupport.UNKNOWN, RuntimeTargetCapabilities().multiWindow.support)
        assertEquals(CapabilitySupport.UNSUPPORTED, Capability(CapabilitySupport.UNSUPPORTED).support)
        assertEquals(RuntimePosture.UNKNOWN, RuntimeTargetCapabilities().posture)
    }

    @Test fun scenarioProjectionPreservesM4Metadata() {
        val planned = PlannedAdaptiveScenario(
            AdaptiveScenarioSpec(
                id = "foldable-unfolded", name = "Unfolded", category = AdaptiveScenario.FOLDABLE_UNFOLDED,
                widthDp = 840, heightDp = 700, tags = setOf(ScenarioTag.FOLDABLE), description = "wide posture"
            ), score = 7, reasons = listOf("POSTURE risk R1", "WIDTH risk R2")
        )
        val projected = RuntimeScenarioDescriptor.from(planned)
        assertEquals("foldable-unfolded", projected.id)
        assertEquals(listOf("POSTURE risk R1", "WIDTH risk R2"), projected.selectionReasons)
        assertEquals(7, projected.selectionScore)
        assertEquals(setOf("FOLDABLE"), projected.tags)
    }

    @Test fun unsupportedDriverRequiresStableReasonCode() {
        assertInvalid { DriverSupport(DriverSupportStatus.UNSUPPORTED) }
        assertEquals("NO_MATCHING_DRIVER", DriverSupport.unsupported("NO_MATCHING_DRIVER").reasonCode)
    }

    @Test fun nonPassingOutcomesRequireReasonCodes() {
        assertInvalid { DriverOutcome(OutcomeStatus.FAILED) }
        assertEquals(OutcomeStatus.PASSED, DriverOutcome(OutcomeStatus.PASSED).status)
    }

    @Test fun timeoutsRejectNonpositiveAndOverflowingValues() {
        assertInvalid { ExecutionTimeouts(runMillis = 0, scenarioMillis = 1) }
        assertInvalid { ExecutionTimeouts(runMillis = Long.MAX_VALUE, scenarioMillis = 1) }
        assertInvalid { ExecutionTimeouts(runMillis = 1, scenarioMillis = 1, operationMillis = -1) }
    }

    @Test fun deadlineUsesInjectableMonotonicClockAndEarliestBound() {
        val clock = FakeClock(100)
        val run = ExecutionDeadline.after(10, clock)
        val scenario = ExecutionDeadline.after(5, clock)
        assertEquals(10_000_000L, run.remainingNanos(clock))
        assertEquals(scenario, ExecutionDeadline.earliest(run, scenario, clock))
        clock.now = 5_000_100
        assertTrue(scenario.isExpired(clock))
        assertEquals(0L, scenario.remainingNanos(clock))
    }

    @Test fun deadlineRejectsOverflowInsteadOfWrapping() {
        val clock = FakeClock(Long.MAX_VALUE - 500_000L)
        val deadline = ExecutionDeadline.after(1, clock)
        assertEquals(1_000_000L, deadline.remainingNanos(clock))
        clock.now = Long.MIN_VALUE + 499_998L
        assertEquals(1L, deadline.remainingNanos(clock))
    }

    @Test fun cancellationIsIdempotentAndObservable() {
        val signal = CancellationSignal()
        assertFalse(signal.isCancelled())
        assertTrue(signal.cancel())
        assertFalse(signal.cancel())
        assertTrue(signal.isCancelled())
        try {
            signal.throwIfCancelled()
            fail("Expected cancellation exception")
        } catch (_: ExecutionCancelledException) { }
    }

    @Test fun aggregationDoesNotCountSkippedOrUnsupportedAsPassed() {
        val descriptor = RuntimeScenarioDescriptor(
            id = "phone", name = "Phone", category = "PHONE", widthDp = 360, heightDp = 800,
            posture = "UNKNOWN", fontScale = 1f, tags = emptySet(), description = "",
            selectionScore = 1, selectionReasons = listOf("risk")
        )
        fun result(state: ExecutionState) = ScenarioExecutionResult(
            scenarioId = descriptor.id, requestedScenario = descriptor, observedCapabilities = null,
            driverId = null, startedAt = null, endedAt = null, elapsedNanos = null, state = state
        )
        val run = RuntimeRunResult(
            runtimeVersion = "m5-a", startedAt = Instant.EPOCH, endedAt = Instant.EPOCH,
            scenarioResults = listOf(result(ExecutionState.PASSED), result(ExecutionState.SKIPPED), result(ExecutionState.UNSUPPORTED))
        )
        assertFalse(run.successful)
        assertEquals(1, run.counts[ExecutionState.PASSED])
        assertEquals(1, run.counts[ExecutionState.SKIPPED])
        assertEquals(1, run.counts[ExecutionState.UNSUPPORTED])
        assertEquals(RunAggregateState.COMPLETED_WITH_FAILURES, run.aggregateState)
    }

    @Test fun emptyRunHasNoMissingScenarioOutcomes() {
        val run = RuntimeRunResult(
            runtimeVersion = "m5-a", startedAt = Instant.EPOCH, endedAt = Instant.EPOCH,
            scenarioResults = emptyList()
        )
        assertTrue(run.successful)
        assertEquals(RunAggregateState.PASSED, run.aggregateState)
    }

    private fun assertInvalid(block: () -> Unit) {
        try { block(); fail("Expected IllegalArgumentException") }
        catch (_: IllegalArgumentException) { }
    }
    private class FakeClock(var now: Long) : MonotonicClock {
        override fun nanoTime(): Long = now
    }
}
