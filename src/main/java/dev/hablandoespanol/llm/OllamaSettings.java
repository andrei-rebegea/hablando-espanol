package dev.hablandoespanol.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * @param url     the address of Ollama; texts of learners are sent nowhere else
 * @param timeout how long to wait for one answer of a model
 */
@ConfigurationProperties("hablando.ollama")
public record OllamaSettings(@DefaultValue("http://localhost:11434") String url,
                             @DefaultValue("60s") Duration timeout) {
}
