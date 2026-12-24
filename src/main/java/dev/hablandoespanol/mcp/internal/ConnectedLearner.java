package dev.hablandoespanol.mcp.internal;

import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.profile.ProfileService;
import io.modelcontextprotocol.modern.server.McpRequestContext;
import org.springframework.ai.mcp.modern.McpTransportContexts;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * The learner whose data a connection may read. It comes from a header that the person sets once in the configuration
 * of the assistant, never from an argument: the model must not be able to choose. The header selects a learner, it
 * does not prove who is asking; like the pages, it trusts whoever uses this computer.
 */
@Component
class ConnectedLearner {

    /** The profile name; percent-encoded when it is not plain ASCII. */
    static final String HEADER = "X-Learner";

    private final ProfileService profiles;

    ConnectedLearner(ProfileService profiles) {
        this.profiles = profiles;
    }

    Optional<Profile> find(McpRequestContext context) {
        return name(context).flatMap(name -> profiles.all().stream().filter(p -> p.name().equalsIgnoreCase(name)).findFirst());
    }

    /** The message goes to the model, so it names no other learner. */
    Profile require(McpRequestContext context) {
        return find(context).orElseThrow(() -> new IllegalStateException(name(context).isEmpty()
                ? "This connection has no learner. Ask the person to add the header \"" + HEADER + ": <profile name>\" to"
                + " the configuration of this MCP server, and do not guess the name."
                : "The learner in the header \"" + HEADER + "\" does not exist. Ask the person to compare it with the name"
                + " of their profile in the application."));
    }

    private static Optional<String> name(McpRequestContext context) {
        String header = McpTransportContexts.header(context, HEADER);
        if (header == null || header.isBlank()) {
            return Optional.empty();
        }
        String name = header.strip();
        try {
            return Optional.of(UriUtils.decode(name, StandardCharsets.UTF_8));
        } catch (IllegalArgumentException e) {
            return Optional.of(name);   // a name with a plain % sign
        }
    }
}
