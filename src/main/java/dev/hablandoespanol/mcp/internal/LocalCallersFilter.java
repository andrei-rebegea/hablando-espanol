package dev.hablandoespanol.mcp.internal;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.InetAddress;
import java.util.Locale;
import java.util.Set;

/**
 * Lets only programs on this computer reach the MCP server. The pages have no passwords and can be opened from other
 * devices at home, but an assistant gets the data in bulk, so its door is narrower.
 * <ul>
 * <li>The caller must have a loopback address: no other device.
 * <li>The request must be addressed to a local name: a web page that points its own domain at 127.0.0.1 (DNS
 * rebinding) is refused.
 * <li>No {@code Origin}: browsers send it, assistants do not. The transport checks this too, but only in the current
 * protocol revision, and changing that setting must not open the door.
 * </ul>
 */
class LocalCallersFilter extends OncePerRequestFilter {

    private static final Set<String> LOCAL_NAMES = Set.of("localhost", "127.0.0.1", "[::1]", "::1");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (isLocal(request.getRemoteAddr()) && LOCAL_NAMES.contains(request.getServerName().toLowerCase(Locale.ROOT))
                && request.getHeader("Origin") == null) {
            chain.doFilter(request, response);
        } else {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        }
    }

    /** The address is always a literal here, so no name is looked up. */
    private static boolean isLocal(String address) throws IOException {
        return InetAddress.getByName(address).isLoopbackAddress();
    }
}
