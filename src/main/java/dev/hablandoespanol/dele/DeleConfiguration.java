package dev.hablandoespanol.dele;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Loads and validates the DELE structure at startup; a broken file fails startup. */
@Configuration(proxyBeanMethods = false)
class DeleConfiguration {

    @Bean
    DeleStructure deleStructure() {
        return DeleStructure.loadDefault();
    }
}
