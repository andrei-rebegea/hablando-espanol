package dev.hablandoespanol;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Clock;

@SpringBootApplication
public class HablandoEspanolApplication {

    public static void main(String[] args) {
        SpringApplication.run(HablandoEspanolApplication.class, args);
    }

    /** The system clock in the default time zone; tests replace it to control "today". */
    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
