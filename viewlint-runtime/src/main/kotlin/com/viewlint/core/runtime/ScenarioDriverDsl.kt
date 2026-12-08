package com.viewlint.core.runtime

/**
 * Small Kotlin factory for explicit scenario drivers.
 *
 * Keeps the stable [ScenarioDriver] SPI intact while removing the repetitive
 * anonymous-object boilerplate from application-owned drivers.
 */
fun scenarioDriver(
    id: String,
    support: (RuntimeScenarioDescriptor, RuntimeTargetCapabilities) -> DriverSupport = { _, _ -> DriverSupport.supported() },
    execute: (ScenarioExecutionContext) -> DriverOutcome
): ScenarioDriver {
    require(id.isNotBlank()) { "Driver ID cannot be blank" }
    return object : ScenarioDriver {
        override val id: String = id
        override fun supportFor(
            scenario: RuntimeScenarioDescriptor,
            capabilities: RuntimeTargetCapabilities
        ): DriverSupport = support(scenario, capabilities)

        override fun execute(context: ScenarioExecutionContext): DriverOutcome = execute(context)
    }
}

/** Records a named checkpoint without requiring drivers to construct observations manually. */
fun ScenarioExecutionContext.checkpoint(
    name: String,
    payload: Map<String, String> = emptyMap()
) {
    observations.record(RuntimeObservation(ObservationType.CHECKPOINT, "driver", name, payload))
}

/**
 * Records an assertion result as runtime evidence.
 *
 * This helper deliberately does not throw or decide the scenario outcome. The driver
 * remains responsible for returning PASSED or FAILED after evaluating its assertions.
 */
fun ScenarioExecutionContext.recordAssertion(
    name: String,
    passed: Boolean,
    message: String? = null,
    payload: Map<String, String> = emptyMap()
) {
    val evidence = payload + ("passed" to passed.toString()) + listOfNotNull(message?.let { "message" to it }).toMap()
    observations.record(RuntimeObservation(ObservationType.ASSERTION, "driver", name, evidence))
    if (!passed && !message.isNullOrBlank()) {
        logs.record(RuntimeLogEntry(RuntimeLogLevel.ERROR, "$name: $message", RuntimeLogSource.DRIVER))
    }
}

/** Writes a driver-originated log entry through the run's bounded/reportable log sink. */
fun ScenarioExecutionContext.log(
    level: RuntimeLogLevel,
    message: String
) {
    logs.record(RuntimeLogEntry(level, message, RuntimeLogSource.DRIVER))
}
