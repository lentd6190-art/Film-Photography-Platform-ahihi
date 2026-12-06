package com.lentd6190art.fpp.booking.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

        private final JwtService jwtService;

        public JwtAuthenticationFilter(JwtService jwtService) {
                this.jwtService = jwtService;
        }

        @Override
        protected void doFilterInternal(
                        HttpServletRequest request,
                        HttpServletResponse response,
                        FilterChain filterChain) throws ServletException, IOException {

                String authorizationHeader = request.getHeader("Authorization");

                if (authorizationHeader == null
                                || !authorizationHeader.startsWith("Bearer ")) {
                        filterChain.doFilter(request, response);
                        return;
                }

                String token = authorizationHeader.substring(7);

                try {
                        if (SecurityContextHolder.getContext()
                                        .getAuthentication() == null) {

                                Claims claims = jwtService.parseToken(token);

                                String userId = claims.getSubject();

                                if (userId == null || userId.isBlank()) {
                                        throw new IllegalArgumentException(
                                                        "JWT subject is missing");
                                }

                                UUID.fromString(userId);

                                Object rolesClaim = claims.get("roles");

                                if (!(rolesClaim instanceof Collection<?> roles)) {
                                        throw new IllegalArgumentException(
                                                        "Invalid roles claim");
                                }

                                List<SimpleGrantedAuthority> authorities = roles.stream()
                                                .map(role -> {
                                                        if (!(role instanceof String roleName)
                                                                        || roleName.isBlank()) {
                                                                throw new IllegalArgumentException(
                                                                                "Invalid role value");
                                                        }

                                                        String authority = roleName.startsWith("ROLE_")
                                                                        ? roleName
                                                                        : "ROLE_" + roleName;

                                                        return new SimpleGrantedAuthority(
                                                                        authority);
                                                })
                                                .toList();

                                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                                                userId,
                                                null,
                                                authorities);

                                SecurityContextHolder.getContext()
                                                .setAuthentication(authentication);
                        }

                } catch (JwtException | IllegalArgumentException exception) {
                        SecurityContextHolder.clearContext();
                }

                filterChain.doFilter(request, response);
        }
}