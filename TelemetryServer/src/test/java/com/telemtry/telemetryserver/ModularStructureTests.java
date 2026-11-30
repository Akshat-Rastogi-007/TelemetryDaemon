package com.telemtry.telemetryserver;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Verifies module boundaries without starting the application context,
 * so it does not need a database.
 */
class ModularStructureTests {

    @Test
    void verifyModularStructure() {
        ApplicationModules modules = ApplicationModules.of(TelemetryServerApplication.class);
        modules.verify();
    }
}
