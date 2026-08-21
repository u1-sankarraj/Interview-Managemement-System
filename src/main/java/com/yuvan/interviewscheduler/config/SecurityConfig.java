package com.yuvan.interviewscheduler.config;

import com.yuvan.interviewscheduler.security.CustomUserDetailsService;
import com.yuvan.interviewscheduler.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Stateless JWT security configuration with role-based authorization rules.
 *
 * Roles: ADMIN, HR, INTERVIEWER, CANDIDATE (see enums.Role).
 * Resource endpoints below are wired ahead of Part 3's controllers so the
 * authorization boundary is defined up front, not bolted on afterward.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true) // enables @PreAuthorize on service/controller methods in Part 3
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable()) // stateless JWT API, no cookies/session -> CSRF not applicable
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Public
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/actuator/health").permitAll()

                // Admin-only user management
                .requestMatchers("/api/admin/**").hasRole("ADMIN")

                // Candidate management: HR and ADMIN create/edit, INTERVIEWER read-only
                .requestMatchers(HttpMethod.POST, "/api/candidates/**").hasAnyRole("HR", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/candidates/**").hasAnyRole("HR", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/candidates/**").hasAnyRole("HR", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/candidates/**").hasAnyRole("HR", "ADMIN", "INTERVIEWER")

                // Interview scheduling: HR/ADMIN schedule, INTERVIEWER/CANDIDATE view their own
                // (per-record ownership checks are enforced in the service layer, Part 3)
                .requestMatchers(HttpMethod.POST, "/api/interviews/**").hasAnyRole("HR", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/interviews/**").hasAnyRole("HR", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/interviews/**").hasAnyRole("HR", "ADMIN")
                // PATCH (status updates) is opened to INTERVIEWER too; InterviewService still
                // enforces that only the *assigned* interviewer (not any interviewer) can act.
                .requestMatchers(HttpMethod.PATCH, "/api/interviews/**").hasAnyRole("HR", "ADMIN", "INTERVIEWER")
                .requestMatchers(HttpMethod.GET, "/api/interviews/**").hasAnyRole("HR", "ADMIN", "INTERVIEWER", "CANDIDATE")

                // Feedback: only interviewers submit, HR/ADMIN read
                .requestMatchers(HttpMethod.POST, "/api/feedback/**").hasRole("INTERVIEWER")
                .requestMatchers(HttpMethod.GET, "/api/feedback/**").hasAnyRole("HR", "ADMIN", "INTERVIEWER")

                .anyRequest().authenticated()
            )
            .authenticationProvider(authenticationProvider())
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("*")); // tighten to specific origins in production
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
