package dev.hablandoespanol.web;

import dev.hablandoespanol.profile.CurrentProfile;
import dev.hablandoespanol.profile.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * Sends requests for learner pages to the chooser when no profile was chosen, and to profile creation when no
 * profile exists yet.
 */
class ProfileRequiredInterceptor implements HandlerInterceptor {

    private final CurrentProfile current;
    private final ProfileService profiles;

    ProfileRequiredInterceptor(CurrentProfile current, ProfileService profiles) {
        this.current = current;
        this.profiles = profiles;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (current.get().isPresent()) {
            return true;
        }
        String target = profiles.anyExists() ? "/" : "/profiles/new";
        response.sendRedirect(request.getContextPath() + target);
        return false;
    }
}
