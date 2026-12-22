package dev.hablandoespanol;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTests {

    private final ApplicationModules modules = ApplicationModules.of(HablandoEspanolApplication.class);

    @Test
    void verifiesModuleBoundaries() {
        modules.verify();
    }
}
