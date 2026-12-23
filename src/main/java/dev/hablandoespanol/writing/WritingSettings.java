package dev.hablandoespanol.writing;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * @param url     the address of Ollama; sentences are sent nowhere else
 * @param model   the model that corrects sentences; the build checks that it was measured
 * @param timeout how long to wait for a correction
 */
@ConfigurationProperties("hablando.writing")
public record WritingSettings(@DefaultValue("http://localhost:11434") String url,
                              @DefaultValue("gemma4:26b") String model,
                              @DefaultValue("60s") Duration timeout) {
}
