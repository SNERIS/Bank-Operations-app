package com.my1project.my1projecg.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserDetailsService userDetailsService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();

        return path.equals("/api/auth/login")
                || path.equals("/api/auth/register");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        /*
         * 1. Kërkojmë cookie-n me emrin "jwt".
         */
        String jwt = extractJwtFromCookies(request);

        /*
         * Nëse request-i nuk ka JWT cookie, vazhdojmë pa autentikim.
         * Spring Security do të vendosë më vonë nëse endpoint-i është publik
         * apo duhet të kthejë 401/403.
         */
        if (jwt == null || jwt.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        final String username;

        /*
         * 2. Nxjerrim username nga token-i.
         */
        try {
            username = jwtService.extractUsername(jwt);

        } catch (ExpiredJwtException e) {
            writeUnauthorizedResponse(
                    response,
                    "Token-i ka skaduar. Bëni login përsëri."
            );
            return;

        } catch (JwtException | IllegalArgumentException e) {
            writeUnauthorizedResponse(
                    response,
                    "Token-i është i pavlefshëm."
            );
            return;
        }

        /*
         * 3. Autentikojmë përdoruesin vetëm nëse nuk është autentikuar ende.
         */
        if (username != null
                && SecurityContextHolder.getContext().getAuthentication() == null) {

            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(username);

            /*
             * 4. Kontrollojmë firmën, skadimin dhe username-in e token-it.
             */
            if (jwtService.isTokenValid(jwt, userDetails.getUsername())) {

                UsernamePasswordAuthenticationToken authenticationToken =
                        new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,
                                userDetails.getAuthorities()
                        );

                authenticationToken.setDetails(
                        new WebAuthenticationDetailsSource()
                                .buildDetails(request)
                );

                /*
                 * 5. Vendosim autentikimin në SecurityContext.
                 */
                SecurityContextHolder.getContext()
                        .setAuthentication(authenticationToken);
            }
        }

        /*
         * 6. Vazhdojmë te filtri tjetër ose te controller-i.
         */
        filterChain.doFilter(request, response);
    }

    private String extractJwtFromCookies(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();

        if (cookies == null) {
            return null;
        }

        return Arrays.stream(cookies)
                .filter(cookie -> "jwt".equals(cookie.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }

    private void writeUnauthorizedResponse(
            HttpServletResponse response,
            String message
    ) throws IOException {

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write(
                "{\"message\":\"" + message + "\"}"
        );
    }
}