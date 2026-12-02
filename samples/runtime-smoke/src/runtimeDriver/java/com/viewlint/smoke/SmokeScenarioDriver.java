package com.viewlint.smoke;

import com.viewlint.core.runtime.DriverOutcome;
import com.viewlint.core.runtime.DriverSupport;
import com.viewlint.core.runtime.OutcomeStatus;
import com.viewlint.core.runtime.RuntimeTargetCapabilities;
import com.viewlint.core.runtime.RuntimeScenarioDescriptor;
import com.viewlint.core.runtime.ScenarioDriver;
import com.viewlint.core.runtime.ScenarioExecutionContext;

public final class SmokeScenarioDriver implements ScenarioDriver {
    @Override
    public String getId() {
        return "viewlint-emulator-smoke";
    }

    @Override
    public DriverSupport supportFor(RuntimeScenarioDescriptor scenario, RuntimeTargetCapabilities capabilities) {
        return DriverSupport.Companion.supported("Deterministic release smoke scenario");
    }

    @Override
    public DriverOutcome execute(ScenarioExecutionContext context) {
        try {
            Thread.sleep(1_500L);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return new DriverOutcome(OutcomeStatus.FAILED, "SMOKE_DRIVER_INTERRUPTED", "Interrupted while waiting for the smoke activity to render");
        }
        context.getObservations().record(
            new com.viewlint.core.runtime.RuntimeObservation(
                com.viewlint.core.runtime.ObservationType.ASSERTION,
                getId(),
                "smoke-driver-executed",
                java.util.Collections.emptyMap(),
                java.time.Instant.now()
            )
        );
        return new DriverOutcome(OutcomeStatus.PASSED, null, "Smoke driver executed on the connected emulator");
    }
}
