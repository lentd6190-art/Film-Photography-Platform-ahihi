package com.lentd6190art.fpp.community.config;

import com.lentd6190art.fpp.community.security.JwtAuthenticationFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

        @Bean
        public FilterRegistrationBean<JwtAuthenticationFilter> jwtAuthenticationFilterRegistration(
                        JwtAuthenticationFilter filter) {
                FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
                registration.setEnabled(false);
                return registration;
        }

        @Bean
        public SecurityFilterChain securityFilterChain(
                        HttpSecurity http,
                        JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {
                http
                                .csrf(AbstractHttpConfigurer::disable)
                                .formLogin(AbstractHttpConfigurer::disable)
                                .httpBasic(AbstractHttpConfigurer::disable)
                                .exceptionHandling(exception -> exception
                                                .authenticationEntryPoint(
                                                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                                                .accessDeniedHandler(
                                                                (request, response, ex) -> response.sendError(
                                                                                HttpStatus.FORBIDDEN.value())))
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers(
                                                                "/error",
                                                                "/actuator/health",
                                                                "/api/actuator/health",
                                                                "/swagger-ui/**",
                                                                "/swagger-ui.html",
                                                                "/v3/api-docs/**")
                                                .permitAll()

                                                // Articles
                                                .requestMatchers(HttpMethod.GET, "/api/search").permitAll()
                                                .requestMatchers(HttpMethod.GET, "/api/articles/mine").authenticated()
                                                .requestMatchers(HttpMethod.GET, "/api/articles").permitAll()
                                                .requestMatchers(HttpMethod.GET, "/api/articles/*").permitAll()

                                                // Tutorials
                                                .requestMatchers(HttpMethod.GET, "/api/tutorials/mine").authenticated()
                                                .requestMatchers(HttpMethod.GET, "/api/tutorials").permitAll()
                                                .requestMatchers(HttpMethod.GET, "/api/tutorials/*").permitAll()

                                                // Discussions - private endpoint before wildcard
                                                .requestMatchers(HttpMethod.GET, "/api/discussions/mine")
                                                .authenticated()
                                                .requestMatchers(HttpMethod.GET, "/api/discussions").permitAll()
                                                .requestMatchers(HttpMethod.GET, "/api/discussions/*").permitAll()
                                                .requestMatchers(HttpMethod.GET, "/api/discussions/*/comments")
                                                .permitAll()

                                                // Comments and replies
                                                .requestMatchers(HttpMethod.GET, "/api/comments/**").permitAll()

                                                // Workshops - private endpoints must come before wildcard
                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/workshops/mine",
                                                                "/api/workshops/registrations/me")
                                                .authenticated()
                                                .requestMatchers(HttpMethod.GET, "/api/workshops").permitAll()
                                                .requestMatchers(HttpMethod.GET, "/api/workshops/*").permitAll()

                                                // Equipment reviews
                                                .requestMatchers(HttpMethod.GET, "/api/equipment-reviews/mine")
                                                .authenticated()
                                                .requestMatchers(HttpMethod.GET, "/api/equipment-reviews")
                                                .permitAll()

                                                // Public content metadata
                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/content/categories",
                                                                "/api/content/tags")
                                                .permitAll()

                                                .anyRequest().authenticated())
                                .addFilterBefore(
                                                jwtAuthenticationFilter,
                                                UsernamePasswordAuthenticationFilter.class);

                return http.build();
        }
}