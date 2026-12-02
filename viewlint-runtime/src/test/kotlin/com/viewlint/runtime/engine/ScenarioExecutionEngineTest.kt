package com.viewlint.runtime.engine

import com.viewlint.core.runtime.*
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class ScenarioExecutionEngineTest {
    private val scenario = RuntimeScenarioDescriptor("phone", "Phone", "PHONE", 360, 800, "UNKNOWN", 1f,
        emptySet(), "", 4, listOf("risk: compact width"))
    private val capabilities = RuntimeTargetCapabilities()

    @Test fun preservesM4OrderReasonsAndRunsOnlyExplicitDrivers() {
        val second = scenario.copy(id = "tablet", name = "Tablet", widthDp = 800)
        val driver = object : ScenarioDriver {
            override val id = "explicit-test-driver"
            override fun supportFor(scenario: RuntimeScenarioDescriptor, capabilities: RuntimeTargetCapabilities) = DriverSupport.supported()
            override fun execute(context: ScenarioExecutionContext): DriverOutcome {
                context.observations.record(RuntimeObservation(ObservationType.ASSERTION, id, "screen rendered"))
                return DriverOutcome(OutcomeStatus.PASSED)
            }
        }
        val run = ScenarioExecutionEngine().execute(listOf(scenario, second), capabilities, listOf(driver), ExecutionTimeouts(5_000, 2_000))
        assertEquals(listOf("phone", "tablet"), run.scenarioResults.map { it.scenarioId })
        assertEquals(listOf("risk: compact width"), run.scenarioResults.first().requestedScenario.selectionReasons)
        assertEquals(1, run.scenarioResults.first().observations.size)
        assertTrue(run.successful)
    }

    @Test fun unsupportedScenarioIsNotReportedAsPassed() {
        val driver = object : ScenarioDriver {
            override val id = "nope"
            override fun supportFor(scenario: RuntimeScenarioDescriptor, capabilities: RuntimeTargetCapabilities) =
                DriverSupport.unsupported("UNSUPPORTED_POSTURE", "No hinge support")
            override fun execute(context: ScenarioExecutionContext) = error("must not execute")
        }
        val result = ScenarioExecutionEngine().execute(listOf(scenario), capabilities, listOf(driver), ExecutionTimeouts(5_000, 2_000)).scenarioResults.single()
        assertEquals(ExecutionState.UNSUPPORTED, result.state)
        assertEquals("UNSUPPORTED_POSTURE", result.reasonCode)
    }

    @Test fun timeoutCancelsDriverAndProducesTerminalTimeout() {
        val started = CountDownLatch(1)
        val driver = object : ScenarioDriver {
            override val id = "blocking"
            override fun supportFor(scenario: RuntimeScenarioDescriptor, capabilities: RuntimeTargetCapabilities) = DriverSupport.supported()
            override fun execute(context: ScenarioExecutionContext): DriverOutcome {
                started.countDown()
                Thread.sleep(10_000)
                return DriverOutcome(OutcomeStatus.PASSED)
            }
        }
        val result = ScenarioExecutionEngine().execute(listOf(scenario), capabilities, listOf(driver),
            ExecutionTimeouts(2_000, 100, cancellationGraceMillis = 50)).scenarioResults.single()
        assertTrue(started.await(1, TimeUnit.SECONDS))
        assertEquals(ExecutionState.TIMED_OUT, result.state)
    }

    @Test fun cancellationBeforeExecutionIsTerminal() {
        val cancellation = CancellationSignal().apply { cancel() }
        val driver = object : ScenarioDriver {
            override val id = "never"
            override fun supportFor(scenario: RuntimeScenarioDescriptor, capabilities: RuntimeTargetCapabilities) = DriverSupport.supported()
            override fun execute(context: ScenarioExecutionContext) = error("must not run")
        }
        val result = ScenarioExecutionEngine().execute(listOf(scenario), capabilities, listOf(driver),
            ExecutionTimeouts(5_000, 2_000), cancellation).scenarioResults.single()
        assertEquals(ExecutionState.CANCELLED, result.state)
    }

    @Test fun driverExceptionBecomesStructuredFailure() {
        val driver = object : ScenarioDriver {
            override val id = "throwing"
            override fun supportFor(scenario: RuntimeScenarioDescriptor, capabilities: RuntimeTargetCapabilities) = DriverSupport.supported()
            override fun execute(context: ScenarioExecutionContext): DriverOutcome = error("boom")
        }
        val result = ScenarioExecutionEngine().execute(listOf(scenario), capabilities, listOf(driver),
            ExecutionTimeouts(5_000, 2_000)).scenarioResults.single()
        assertEquals(ExecutionState.FAILED, result.state)
        assertEquals("DRIVER_EXCEPTION", result.reasonCode)
        assertTrue(result.primaryFailure!!.contains("boom"))
    }

    @Test fun duplicateDriverIdsAreRejected() {
        val driver = object : ScenarioDriver {
            override val id = "duplicate"
            override fun supportFor(scenario: RuntimeScenarioDescriptor, capabilities: RuntimeTargetCapabilities) = DriverSupport.supported()
            override fun execute(context: ScenarioExecutionContext) = DriverOutcome(OutcomeStatus.PASSED)
        }
        try { ScenarioExecutionEngine().execute(listOf(scenario), capabilities, listOf(driver, driver), ExecutionTimeouts(1000, 1000)); fail("Expected duplicate ID rejection") }
        catch (_: IllegalArgumentException) { }
    }
}
