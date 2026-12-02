package com.viewlint.runtime.engine

import com.viewlint.core.runtime.*
import java.time.Instant
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

class ScenarioExecutionEngine(private val clock: MonotonicClock = SystemMonotonicClock) {
    fun execute(
        scenarios: List<RuntimeScenarioDescriptor>,
        capabilities: RuntimeTargetCapabilities,
        drivers: List<ScenarioDriver>,
        timeouts: ExecutionTimeouts,
        cancellation: CancellationSignal = CancellationSignal(),
        onScenarioCompleted: ((ScenarioExecutionResult) -> Unit)? = null
    ): RuntimeRunResult {
        require(drivers.all { it.id.isNotBlank() }) { "Driver IDs cannot be blank" }
        require(drivers.map { it.id }.distinct().size == drivers.size) { "Driver IDs must be unique" }
        val startedAt = Instant.now()
        val runDeadline = ExecutionDeadline.after(timeouts.runMillis, clock)
        val results = scenarios.map { scenario ->
            executeOne(scenario, capabilities, drivers, timeouts, runDeadline, cancellation).also { result ->
                onScenarioCompleted?.invoke(result)
            }
        }
        return RuntimeRunResult(runtimeVersion = "m5", startedAt = startedAt, endedAt = Instant.now(), scenarioResults = results)
    }

    private fun executeOne(
        scenario: RuntimeScenarioDescriptor,
        capabilities: RuntimeTargetCapabilities,
        drivers: List<ScenarioDriver>,
        timeouts: ExecutionTimeouts,
        runDeadline: ExecutionDeadline,
        cancellation: CancellationSignal
    ): ScenarioExecutionResult {
        val state = ExecutionStateMachine()
        val startedAt = Instant.now()
        val scenarioStart = clock.nanoTime()
        fun result(
            terminal: ExecutionState, driverId: String? = null, reason: String? = null, message: String? = null,
            observations: List<RuntimeObservation> = emptyList(), logs: List<RuntimeLogEntry> = emptyList(),
            failure: String? = null
        ) = ScenarioExecutionResult(
            scenarioId = scenario.id, requestedScenario = scenario, observedCapabilities = capabilities,
            driverId = driverId, startedAt = startedAt, endedAt = Instant.now(),
            elapsedNanos = (clock.nanoTime() - scenarioStart).coerceAtLeast(0L), state = terminal,
            reasonCode = reason, message = message, observations = observations, logs = logs, primaryFailure = failure
        )

        if (cancellation.isCancelled()) {
            state.transition(ExecutionState.CANCELLED)
            return result(state.state, reason = "CANCELLED", message = "Run cancelled before scenario start")
        }
        if (runDeadline.isExpired(clock)) {
            state.transition(ExecutionState.TIMED_OUT)
            return result(state.state, reason = "RUN_TIMEOUT", message = "Overall runtime deadline elapsed")
        }

        state.transition(ExecutionState.PREPARING)
        val driver = drivers.firstOrNull { it.supportFor(scenario, capabilities).status == DriverSupportStatus.SUPPORTED }
        if (driver == null) {
            val firstSupport = drivers.firstOrNull()?.supportFor(scenario, capabilities)
            state.transition(ExecutionState.UNSUPPORTED)
            return result(state.state, reason = firstSupport?.reasonCode ?: "NO_MATCHING_DRIVER",
                message = firstSupport?.explanation ?: "No registered driver supports this scenario")
        }
        val deadline = ExecutionDeadline.earliest(
            runDeadline, ExecutionDeadline.after(timeouts.scenarioMillis, clock), clock
        )
        if (deadline.isExpired(clock)) {
            state.transition(ExecutionState.TIMED_OUT)
            return result(state.state, driver.id, "SCENARIO_TIMEOUT", "Deadline elapsed before driver start")
        }
        if (cancellation.isCancelled()) {
            state.transition(ExecutionState.CANCELLED)
            return result(state.state, driver.id, "CANCELLED", "Run cancelled during preparation")
        }

        val observations = java.util.Collections.synchronizedList(mutableListOf<RuntimeObservation>())
        val logs = java.util.Collections.synchronizedList(mutableListOf<RuntimeLogEntry>())
        val signal = CancellationSignal()
        state.transition(ExecutionState.RUNNING)
        val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "viewlint-scenario-${scenario.id}").apply { isDaemon = true }
        }
        val future = executor.submit<DriverOutcome> {
            driver.execute(ScenarioExecutionContext(
                scenario, capabilities, deadline, signal,
                object : RuntimeObservationSink { override fun record(observation: RuntimeObservation) { observations += observation } },
                object : RuntimeLogSink { override fun record(entry: RuntimeLogEntry) { logs += entry } }
            ))
        }
        return try {
            var outcome: DriverOutcome? = null
            while (outcome == null) {
                if (cancellation.isCancelled()) {
                    signal.cancel()
                    future.cancel(true)
                    state.transition(ExecutionState.CANCELLED)
                    return result(state.state, driver.id, "CANCELLED", "Run cancelled while driver was executing", observations.toList(), logs.toList())
                }
                val remaining = deadline.remainingNanos(clock)
                if (remaining == 0L) throw TimeoutException("Scenario deadline elapsed")
                try {
                    outcome = future.get(minOf(remaining, TimeUnit.MILLISECONDS.toNanos(50)), TimeUnit.NANOSECONDS)
                } catch (_: TimeoutException) {
                    if (deadline.isExpired(clock)) throw TimeoutException("Scenario deadline elapsed")
                }
            }
            val completedOutcome = outcome ?: error("Driver completed without an outcome")
            if (cancellation.isCancelled()) {
                signal.cancel()
                state.transition(ExecutionState.CANCELLED)
                result(state.state, driver.id, "CANCELLED", "Run cancelled while driver was executing", observations.toList(), logs.toList())
            } else {
                val terminal = when (completedOutcome.status) {
                    OutcomeStatus.PASSED -> ExecutionState.PASSED
                    OutcomeStatus.FAILED -> ExecutionState.FAILED
                    OutcomeStatus.SKIPPED -> ExecutionState.SKIPPED
                    OutcomeStatus.UNSUPPORTED -> ExecutionState.UNSUPPORTED
                }
                state.transition(terminal)
                result(terminal, driver.id, completedOutcome.reasonCode, completedOutcome.message, observations.toList(), logs.toList(),
                    if (terminal == ExecutionState.FAILED) completedOutcome.message else null)
            }
        } catch (_: TimeoutException) {
            signal.cancel()
            future.cancel(true)
            state.transition(ExecutionState.TIMED_OUT)
            result(state.state, driver.id, "SCENARIO_TIMEOUT", "Scenario exceeded its execution deadline", observations.toList(), logs.toList())
        } catch (failure: ExecutionException) {
            state.transition(ExecutionState.FAILED)
            val cause = failure.cause ?: failure
            result(state.state, driver.id, "DRIVER_EXCEPTION", cause.message ?: cause.javaClass.name,
                observations.toList(), logs.toList(), cause.toString())
        } catch (failure: InterruptedException) {
            Thread.currentThread().interrupt()
            signal.cancel()
            future.cancel(true)
            state.transition(ExecutionState.CANCELLED)
            result(state.state, driver.id, "CANCELLED", "Execution thread interrupted", observations.toList(), logs.toList(), failure.toString())
        } finally {
            executor.shutdownNow()
            executor.awaitTermination(timeouts.cancellationGraceMillis, TimeUnit.MILLISECONDS)
        }
    }
}
