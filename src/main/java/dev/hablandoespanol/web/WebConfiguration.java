package dev.hablandoespanol.web;

import dev.hablandoespanol.profile.CurrentProfile;
import dev.hablandoespanol.profile.ProfileService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
class WebConfiguration implements WebMvcConfigurer {

    /**
     * Addresses that work without a current profile. Everything else shows or records learner data. The MCP server
     * has no session: it finds its learner, and checks its callers, on its own.
     */
    static final String[] OPEN_PATHS = {"/", "/choose/*", "/profiles/new", "/css/**", "/webjars/**", "/error",
            "/favicon.ico", "/mcp"};

    private final CurrentProfile current;
    private final ProfileService profiles;

    WebConfiguration(CurrentProfile current, ProfileService profiles) {
        this.current = current;
        this.profiles = profiles;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new ProfileRequiredInterceptor(current, profiles))
                .addPathPatterns("/**")
                .excludePathPatterns(OPEN_PATHS);
    }
}
