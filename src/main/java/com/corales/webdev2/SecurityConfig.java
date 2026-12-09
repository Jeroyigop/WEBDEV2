package com.corales.webdev2;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

import tools.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ObjectMapper objectMapper) throws Exception {
        HttpSessionCsrfTokenRepository csrfTokenRepository = new HttpSessionCsrfTokenRepository();
        csrfTokenRepository.setHeaderName("X-CSRF-TOKEN");

        http
                .csrf(csrf -> csrf.csrfTokenRepository(csrfTokenRepository))
                .cors(cors -> { })
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.OPTIONS, "/api/**").permitAll()
                        .requestMatchers("/", "/index.html", "/styles.css", "/app.js", "/favicon.ico", "/error")
                        .permitAll()
                        .requestMatchers("/api/csrf", "/api/login", "/api/logout", "/api/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole("READER", "MANAGER")
                        .requestMatchers("/api/**").hasRole("MANAGER")
                        .anyRequest().denyAll())
                .formLogin(login -> login
                        .loginProcessingUrl("/api/login")
                        .successHandler(loginSuccessHandler(objectMapper))
                        .failureHandler(loginFailureHandler(objectMapper))
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/api/logout")
                        .logoutSuccessHandler((request, response, authentication) ->
                                response.setStatus(HttpServletResponse.SC_NO_CONTENT))
                        .permitAll())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) ->
                                writeError(response, objectMapper, HttpServletResponse.SC_UNAUTHORIZED,
                                        "Authentication is required."))
                        .accessDeniedHandler((request, response, exception) ->
                                writeError(response, objectMapper, HttpServletResponse.SC_FORBIDDEN,
                                        "Access is forbidden or the CSRF token is invalid.")));
        return http.build();
    }

    private AuthenticationSuccessHandler loginSuccessHandler(ObjectMapper objectMapper) {
        return (request, response, authentication) ->
                writeJson(response, objectMapper, HttpServletResponse.SC_OK,
                        new CurrentUserResponse(authentication.getName(),
                                authentication.getAuthorities().stream()
                                        .filter(authority -> authority.getAuthority().startsWith("ROLE_"))
                                        .map(authority -> authority.getAuthority().substring("ROLE_".length()))
                                        .findFirst()
                                        .orElse("")));
    }

    private AuthenticationFailureHandler loginFailureHandler(ObjectMapper objectMapper) {
        return (request, response, exception) ->
                writeError(response, objectMapper, HttpServletResponse.SC_UNAUTHORIZED,
                        "Invalid username or password.");
    }

    private void writeError(HttpServletResponse response, ObjectMapper objectMapper, int status, String message)
            throws IOException {
        writeJson(response, objectMapper, status,
                new ErrorResponse(status, message, Instant.now(), List.of()));
    }

    private void writeJson(HttpServletResponse response, ObjectMapper objectMapper, int status, Object body)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), body);
    }

}
