package dev.hablandoespanol.writing;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** @param model the model that corrects sentences; the build checks that it was measured */
@ConfigurationProperties("hablando.writing")
public record WritingSettings(@DefaultValue("gemma4:26b") String model) {
}
