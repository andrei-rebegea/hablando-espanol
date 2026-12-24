package dev.hablandoespanol.questions;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** @param model the model that answers grammar questions; the build checks that it was measured */
@ConfigurationProperties("hablando.questions")
public record QuestionSettings(@DefaultValue("gemma4:26b") String model) {
}
