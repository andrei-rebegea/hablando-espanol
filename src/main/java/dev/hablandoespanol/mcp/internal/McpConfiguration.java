package dev.hablandoespanol.mcp.internal;

import io.modelcontextprotocol.server.McpTransportContextExtractor;
import org.springframework.ai.mcp.modern.McpTransportContexts;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.function.ServerRequest;

import java.util.List;

@Configuration(proxyBeanMethods = false)
@ConditionalOnBooleanProperty("spring.ai.mcp.server.enabled")
class McpConfiguration {

    @Bean
    FilterRegistrationBean<LocalCallersFilter> localCallersFilter() {
        var registration = new FilterRegistrationBean<>(new LocalCallersFilter());
        registration.addUrlPatterns("/mcp", "/mcp/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    /** Of all the headers, the tools see only this one. */
    @Bean
    McpTransportContextExtractor<ServerRequest> learnerHeader() {
        return request -> McpTransportContexts.fromHeaders(List.of(ConnectedLearner.HEADER),
                request.headers().asHttpHeaders()::get);
    }
}
