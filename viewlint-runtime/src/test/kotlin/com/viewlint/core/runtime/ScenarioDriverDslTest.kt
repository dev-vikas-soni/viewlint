package com.viewlint.core.runtime

import org.junit.Assert.*
import org.junit.Test

class ScenarioDriverDslTest {
    private val scenario = RuntimeScenarioDescriptor(
        "phone", "Phone", "PHONE", 360, 800, "UNKNOWN", 1f,
        emptySet(), "Compact device", 3, listOf("compact-width")
    )

    @Test fun factoryCreatesStableDriverAndDelegatesSupportAndExecution() {
        val driver = scenarioDriver(
            id = "phone-driver",
            support = { candidate, _ ->
                if (candidate.widthDp < 600) DriverSupport.supported()
                else DriverSupport.unsupported("WIDTH_NOT_SUPPORTED")
            },
            execute = { DriverOutcome(OutcomeStatus.PASSED) }
        )
        assertEquals("phone-driver", driver.id)
        assertEquals(DriverSupportStatus.SUPPORTED, driver.supportFor(scenario, RuntimeTargetCapabilities()).status)
        assertEquals(OutcomeStatus.PASSED, driver.execute(context()).status)
    }

    @Test fun rejectsBlankDriverIds() {
        try {
            scenarioDriver(" ") { DriverOutcome(OutcomeStatus.PASSED) }
            fail("Expected blank ID to be rejected")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun contextHelpersRecordCheckpointAssertionAndLog() {
        val observations = mutableListOf<RuntimeObservation>()
        val logs = mutableListOf<RuntimeLogEntry>()
        val context = context(
            object : RuntimeObservationSink { override fun record(observation: RuntimeObservation) { observations += observation } },
            object : RuntimeLogSink { override fun record(entry: RuntimeLogEntry) { logs += entry } }
        )
        context.checkpoint("screen-ready", mapOf("route" to "home"))
        context.recordAssertion("title-visible", false, "Title was not visible")
        context.log(RuntimeLogLevel.INFO, "Driver reached home")
        assertEquals(listOf(ObservationType.CHECKPOINT, ObservationType.ASSERTION), observations.map { it.type })
        assertEquals("false", observations.last().payload["passed"])
        assertEquals("Title was not visible", observations.last().payload["message"])
        assertEquals(2, logs.size)
        assertEquals(RuntimeLogSource.DRIVER, logs.last().source)
    }

    private fun context(
        observations: RuntimeObservationSink = object : RuntimeObservationSink { override fun record(observation: RuntimeObservation) {} },
        logs: RuntimeLogSink = object : RuntimeLogSink { override fun record(entry: RuntimeLogEntry) {} }
    ) = ScenarioExecutionContext(
        scenario, RuntimeTargetCapabilities(), ExecutionDeadline.after(5_000, SystemMonotonicClock),
        CancellationSignal(), observations, logs
    )
}
