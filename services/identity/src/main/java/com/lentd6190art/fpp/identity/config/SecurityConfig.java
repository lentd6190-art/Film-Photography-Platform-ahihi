package com.lentd6190art.fpp.identity.config;

import com.lentd6190art.fpp.identity.handler.OAuth2LoginSuccessHandler;
import com.lentd6190art.fpp.identity.repository.UserRepository;
import com.lentd6190art.fpp.identity.service.GoogleOAuth2UserService;
import com.lentd6190art.fpp.identity.service.JwtService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter(
            JwtService jwtService,
            UserRepository userRepository
    ) {
        return new JwtAuthenticationFilter(jwtService, userRepository);
    }

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter>
    jwtAuthenticationFilterRegistration(
            JwtAuthenticationFilter jwtAuthenticationFilter
    ) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                new FilterRegistrationBean<>(jwtAuthenticationFilter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            ObjectProvider<GoogleOAuth2UserService> googleOAuth2UserServiceProvider,
            ObjectProvider<OAuth2LoginSuccessHandler> oauth2LoginSuccessHandlerProvider,
            ObjectProvider<ClientRegistrationRepository> clientRegistrationRepositoryProvider
    ) throws Exception {

        http
            .csrf(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .exceptionHandling(exception -> exception
                .authenticationEntryPoint(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)
                )
                .accessDeniedHandler((request, response, accessDeniedException) ->
                    response.sendError(HttpStatus.FORBIDDEN.value())
                )
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/error",
                    "/health",
                    "/api/v1/auth/register",
                    "/api/v1/auth/register/provider",
                    "/api/v1/auth/login",
                    "/api/v1/auth/refresh-token",
                    "/oauth2/authorization/**",
                    "/login/oauth2/code/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/v3/api-docs/**"
                ).permitAll()
                .requestMatchers("/api/v1/admin/**")
                    .hasRole("ADMINISTRATOR")
                .requestMatchers("/api/v1/providers/**")
                    .hasRole("SERVICE_PROVIDER")
                .requestMatchers("/api/v1/experts/**")
                    .hasRole("PHOTOGRAPHY_EXPERT")
                .requestMatchers("/api/v1/photographers/**")
                    .hasRole("PHOTOGRAPHER")
                .anyRequest().authenticated()
            )
            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
            );

        GoogleOAuth2UserService googleOAuth2UserService =
                googleOAuth2UserServiceProvider.getIfAvailable();
        OAuth2LoginSuccessHandler successHandler =
                oauth2LoginSuccessHandlerProvider.getIfAvailable();
        ClientRegistrationRepository registrations =
                clientRegistrationRepositoryProvider.getIfAvailable();

        if (googleOAuth2UserService != null
                && successHandler != null
                && registrations != null
                && registrations.findByRegistrationId("google") != null) {
            http.oauth2Login(oauth -> oauth
                .userInfoEndpoint(userInfo -> userInfo
                    .oidcUserService(googleOAuth2UserService)
                )
                .successHandler(successHandler)
                .failureHandler((request, response, exception) -> {
                    response.setStatus(HttpStatus.UNAUTHORIZED.value());
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    response.getWriter().write(
                        "{\"error\":\"oauth_authentication_failed\","
                            + "\"message\":\"Google authentication failed\"}"
                    );
                })
            );
        }

        return http.build();
    }
}