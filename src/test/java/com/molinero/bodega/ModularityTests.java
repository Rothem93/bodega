package com.molinero.bodega;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTests {

    @Test
    void verifyModularity() {
        var modules = ApplicationModules.of(BodegaApplication.class);
        modules.verify();
    }
}
