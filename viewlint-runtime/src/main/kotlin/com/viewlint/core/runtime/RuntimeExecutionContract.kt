package com.viewlint.core.runtime

import com.viewlint.core.validation.AdaptiveScenarioSpec
import com.viewlint.core.validation.PlannedAdaptiveScenario
import java.time.Instant
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

enum class ExecutionState(val terminal: Boolean) {
    QUEUED(false), PREPARING(false), RUNNING(false),
    PASSED(true), FAILED(true), SKIPPED(true), TIMED_OUT(true), CANCELLED(true), UNSUPPORTED(true)
}

object ExecutionTransitions {
    private val allowed = mapOf(
        ExecutionState.QUEUED to setOf(ExecutionState.PREPARING, ExecutionState.SKIPPED, ExecutionState.TIMED_OUT, ExecutionState.CANCELLED, ExecutionState.UNSUPPORTED),
        ExecutionState.PREPARING to setOf(ExecutionState.RUNNING, ExecutionState.FAILED, ExecutionState.SKIPPED, ExecutionState.TIMED_OUT, ExecutionState.CANCELLED, ExecutionState.UNSUPPORTED),
        ExecutionState.RUNNING to setOf(ExecutionState.PASSED, ExecutionState.FAILED, ExecutionState.TIMED_OUT, ExecutionState.CANCELLED)
    )
    fun canTransition(from: ExecutionState, to: ExecutionState): Boolean = to in allowed[from].orEmpty()
    fun requireTransition(from: ExecutionState, to: ExecutionState) {
        require(canTransition(from, to)) { "Invalid execution transition: $from -> $to" }
    }
}

class ExecutionStateMachine(initial: ExecutionState = ExecutionState.QUEUED) {
    var state: ExecutionState = initial
        private set
    fun transition(next: ExecutionState): ExecutionState {
        ExecutionTransitions.requireTransition(state, next)
        state = next
        return state
    }
}

enum class CapabilitySupport { SUPPORTED, UNSUPPORTED, UNKNOWN }
data class Capability(val support: CapabilitySupport, val detail: String? = null)
enum class RuntimeOrientation { PORTRAIT, LANDSCAPE, SQUARE, UNKNOWN }
enum class RuntimeLayoutDirection { LTR, RTL, UNKNOWN }
enum class RuntimePosture { FLAT, HALF_OPENED, FOLDED, UNKNOWN }

data class RuntimeDisplay(val widthDp: Int?, val heightDp: Int?, val density: Float?) {
    init {
        require(widthDp == null || widthDp > 0) { "Display width must be positive when known" }
        require(heightDp == null || heightDp > 0) { "Display height must be positive when known" }
        require(density == null || (density > 0f && density.isFinite())) { "Display density must be finite and positive when known" }
    }
}

data class RuntimeTargetCapabilities(
    val apiLevel: Int? = null,
    val buildFingerprint: String? = null,
    val display: RuntimeDisplay = RuntimeDisplay(null, null, null),
    val orientation: RuntimeOrientation = RuntimeOrientation.UNKNOWN,
    val fontScaleOverride: Capability = Capability(CapabilitySupport.UNKNOWN),
    val multiWindow: Capability = Capability(CapabilitySupport.UNKNOWN),
    val resizableWindow: Capability = Capability(CapabilitySupport.UNKNOWN),
    val displayFeatures: Capability = Capability(CapabilitySupport.UNKNOWN),
    val posture: RuntimePosture = RuntimePosture.UNKNOWN,
    val postureKnown: Boolean = false,
    val localeOverride: Capability = Capability(CapabilitySupport.UNKNOWN),
    val layoutDirection: RuntimeLayoutDirection = RuntimeLayoutDirection.UNKNOWN,
    val themeOverride: Capability = Capability(CapabilitySupport.UNKNOWN)
) {
    init {
        require(apiLevel == null || apiLevel > 0) { "API level must be positive when known" }
        require(buildFingerprint == null || buildFingerprint.isNotBlank()) { "Build fingerprint cannot be blank" }
    }
}

/** Runtime projection only: M4 owns selection, ranking, reasons and order. */
data class RuntimeScenarioDescriptor(
    val id: String, val name: String, val category: String,
    val widthDp: Int, val heightDp: Int, val posture: String,
    val fontScale: Float, val tags: Set<String>, val description: String,
    val selectionScore: Int, val selectionReasons: List<String>
) {
    init {
        require(id.isNotBlank()) { "Scenario ID cannot be blank" }
        require(name.isNotBlank()) { "Scenario name cannot be blank" }
        require(widthDp > 0 && heightDp > 0) { "Scenario dimensions must be positive" }
        require(fontScale > 0f && fontScale.isFinite()) { "Font scale must be finite and positive" }
        require(selectionScore >= 0) { "Selection score cannot be negative" }
    }
    companion object {
        fun from(planned: PlannedAdaptiveScenario): RuntimeScenarioDescriptor {
            val scenario: AdaptiveScenarioSpec = planned.scenario
            return RuntimeScenarioDescriptor(
                scenario.id, scenario.name, scenario.category.name, scenario.widthDp, scenario.heightDp,
                scenario.posture.name, scenario.fontScale, scenario.tags.map { it.name }.toSortedSet(),
                scenario.description, planned.score, planned.reasons.toList()
            )
        }
    }
}

enum class DriverSupportStatus { SUPPORTED, UNSUPPORTED }
data class DriverSupport(val status: DriverSupportStatus, val reasonCode: String? = null, val explanation: String? = null) {
    init {
        if (status == DriverSupportStatus.UNSUPPORTED) require(!reasonCode.isNullOrBlank()) {
            "Unsupported drivers require a stable reason code"
        }
    }
    companion object {
        fun supported(explanation: String? = null) = DriverSupport(DriverSupportStatus.SUPPORTED, explanation = explanation)
        fun unsupported(reasonCode: String, explanation: String? = null) =
            DriverSupport(DriverSupportStatus.UNSUPPORTED, reasonCode, explanation)
    }
}

enum class ObservationType { ASSERTION, CHECKPOINT, LIFECYCLE, CUSTOM }
data class RuntimeObservation(
    val type: ObservationType, val source: String, val name: String,
    val payload: Map<String, String> = emptyMap(), val timestamp: Instant = Instant.now()
) {
    init {
        require(source.isNotBlank()) { "Observation source cannot be blank" }
        require(name.isNotBlank()) { "Observation name cannot be blank" }
    }
}
enum class RuntimeLogLevel { DEBUG, INFO, WARN, ERROR }
enum class RuntimeLogSource { DRIVER, ADAPTER, ENGINE }
data class RuntimeLogEntry(
    val level: RuntimeLogLevel, val message: String, val source: RuntimeLogSource,
    val timestamp: Instant = Instant.now()
) {
    init { require(message.isNotBlank()) { "Log message cannot be blank" } }
}

enum class OutcomeStatus { PASSED, FAILED, SKIPPED, UNSUPPORTED }
data class DriverOutcome(val status: OutcomeStatus, val reasonCode: String? = null, val message: String? = null) {
    init {
        if (status == OutcomeStatus.FAILED || status == OutcomeStatus.SKIPPED || status == OutcomeStatus.UNSUPPORTED) {
            require(!reasonCode.isNullOrBlank()) { "$status outcomes require a reason code" }
        }
    }
}

interface MonotonicClock { fun nanoTime(): Long }
object SystemMonotonicClock : MonotonicClock { override fun nanoTime(): Long = System.nanoTime() }

data class ExecutionTimeouts(
    val runMillis: Long, val scenarioMillis: Long, val operationMillis: Long? = null,
    val cleanupMillis: Long = 10_000, val cancellationGraceMillis: Long = 1_000
) {
    init {
        listOfNotNull(runMillis, scenarioMillis, operationMillis, cleanupMillis, cancellationGraceMillis).forEach {
            require(it > 0) { "Timeout values must be positive" }
            require(it <= Long.MAX_VALUE / NANOS_PER_MILLI) { "Timeout exceeds the supported monotonic range" }
        }
    }
    companion object { private const val NANOS_PER_MILLI = 1_000_000L }
}

data class ExecutionDeadline private constructor(val deadlineNanos: Long) {
    fun remainingNanos(clock: MonotonicClock): Long = (deadlineNanos - clock.nanoTime()).coerceAtLeast(0L)
    fun isExpired(clock: MonotonicClock): Boolean = remainingNanos(clock) == 0L
    companion object {
        fun after(timeoutMillis: Long, clock: MonotonicClock): ExecutionDeadline {
            require(timeoutMillis > 0) { "Timeout must be positive" }
            require(timeoutMillis <= Long.MAX_VALUE / 1_000_000L) { "Timeout exceeds the supported monotonic range" }
            val nanos = timeoutMillis * 1_000_000L
            return ExecutionDeadline(clock.nanoTime() + nanos)
        }
        fun earliest(first: ExecutionDeadline, second: ExecutionDeadline, clock: MonotonicClock): ExecutionDeadline =
            if (first.remainingNanos(clock) <= second.remainingNanos(clock)) first else second
    }
}

class CancellationSignal {
    private val cancelled = AtomicBoolean(false)
    fun cancel(): Boolean = cancelled.compareAndSet(false, true)
    fun isCancelled(): Boolean = cancelled.get()
    fun throwIfCancelled() { if (isCancelled()) throw ExecutionCancelledException() }
}
class ExecutionCancelledException : RuntimeException("Runtime execution was cancelled")

interface RuntimeObservationSink { fun record(observation: RuntimeObservation) }
interface RuntimeLogSink { fun record(entry: RuntimeLogEntry) }
data class ScenarioExecutionContext(
    val scenario: RuntimeScenarioDescriptor, val capabilities: RuntimeTargetCapabilities,
    val deadline: ExecutionDeadline, val cancellation: CancellationSignal,
    val observations: RuntimeObservationSink, val logs: RuntimeLogSink
)
interface ScenarioDriver {
    val id: String
    fun supportFor(scenario: RuntimeScenarioDescriptor, capabilities: RuntimeTargetCapabilities): DriverSupport
    fun execute(context: ScenarioExecutionContext): DriverOutcome
}

data class ScenarioExecutionResult(
    val scenarioId: String, val requestedScenario: RuntimeScenarioDescriptor,
    val observedCapabilities: RuntimeTargetCapabilities?, val driverId: String?,
    val startedAt: Instant?, val endedAt: Instant?, val elapsedNanos: Long?,
    val state: ExecutionState, val reasonCode: String? = null, val message: String? = null,
    val observations: List<RuntimeObservation> = emptyList(), val logs: List<RuntimeLogEntry> = emptyList(),
    val primaryFailure: String? = null, val secondaryDiagnostics: List<String> = emptyList()
) {
    init {
        require(scenarioId == requestedScenario.id) { "Result scenario ID must match its descriptor" }
        require(state.terminal) { "Scenario result must have a terminal state" }
        require(elapsedNanos == null || elapsedNanos >= 0) { "Elapsed time cannot be negative" }
    }
}

enum class RunAggregateState { PASSED, COMPLETED_WITH_FAILURES, CANCELLED }
data class RuntimeRunResult(
    val runId: String = UUID.randomUUID().toString(), val variant: String? = null,
    val artifactIdentity: String? = null, val runtimeVersion: String,
    val startedAt: Instant, val endedAt: Instant, val scenarioResults: List<ScenarioExecutionResult>
) {
    init {
        require(runId.isNotBlank()) { "Run ID cannot be blank" }
        require(runtimeVersion.isNotBlank()) { "Runtime version cannot be blank" }
        require(!endedAt.isBefore(startedAt)) { "Run end cannot precede run start" }
    }
    val counts: Map<ExecutionState, Int>
        get() = ExecutionState.values().filter { it.terminal }.associateWith { state -> scenarioResults.count { it.state == state } }
    val aggregateState: RunAggregateState
        get() = when {
            scenarioResults.any { it.state == ExecutionState.CANCELLED } -> RunAggregateState.CANCELLED
            scenarioResults.all { it.state == ExecutionState.PASSED } -> RunAggregateState.PASSED
            else -> RunAggregateState.COMPLETED_WITH_FAILURES
        }
    val successful: Boolean get() = scenarioResults.all { it.state == ExecutionState.PASSED }
}
