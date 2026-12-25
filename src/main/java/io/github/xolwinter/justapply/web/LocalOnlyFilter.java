package io.github.xolwinter.justapply.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * The app has no login because it only listens on this computer. Other websites open in the same browser could
 * still try to reach it, so unknown host names (DNS rebinding) and writes without our header (CSRF) are refused.
 */
@Component
class LocalOnlyFilter extends OncePerRequestFilter {

    private static final Set<String> HOSTS = Set.of("localhost", "127.0.0.1");
    private static final Set<String> READS = Set.of("GET", "HEAD");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean fromApp = READS.contains(request.getMethod()) || "1".equals(request.getHeader("X-JustApply"));
        if (HOSTS.contains(request.getServerName()) && fromApp) {
            chain.doFilter(request, response);
        } else {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        }
    }
}
