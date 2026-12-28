package com.mpeda.app.config;

import com.mpeda.app.entity.UserRole;
import com.mpeda.app.repository.UserRepository;
import com.mpeda.app.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserRepository userRepository;

    @Bean
    public UserDetailsService userDetailsService() {
        return identifier -> userRepository.findByUserIdOrEmailOrMobileNumber(identifier, identifier, identifier)
                .map(user -> {
                    java.util.List<org.springframework.security.core.authority.SimpleGrantedAuthority> authorities = user.getUserRoles() != null && !user.getUserRoles().isEmpty()
                            ? user.getUserRoles().stream()
                                    .filter(UserRole::getIsActive)
                                    .map(ur -> {
                                        String name = ur.getRole().getName();
                                        return new org.springframework.security.core.authority.SimpleGrantedAuthority(name.startsWith("ROLE_") ? name : "ROLE_" + name);
                                    })
                                    .collect(java.util.stream.Collectors.toList())
                            : java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER"));

                    String credential = (user.getPassword() != null && !user.getPassword().isBlank())
                            ? user.getPassword()
                            : (user.getMpin() != null ? user.getMpin() : "");

                    String preferredUsername = user.getUserId() != null && !user.getUserId().isBlank()
                            ? user.getUserId()
                            : (user.getEmail() != null && !user.getEmail().isBlank() ? user.getEmail() : user.getMobileNumber());

                    return org.springframework.security.core.userdetails.User.builder()
                            .username(preferredUsername)
                            .password(credential)
                            .authorities(authorities)
                            .build();
                })
                .orElseThrow(() -> new UsernameNotFoundException("User not found with identifier: " + identifier));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService());
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtAuthFilter) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authenticationProvider(authenticationProvider())
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
            .authorizeHttpRequests(auth -> auth
                // Allow CORS preflight requests
                .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()
                // Web Application Public Endpoints
                .requestMatchers(
                    "/api/v1/web/auth/login",
                    "/api/v1/web/auth/refresh-token",
                    "/api/v1/web/auth/forgot-password",
                    "/api/v1/web/auth/reset-password"
                ).permitAll()
                // Web Application Super Admin User Creation & Management
                .requestMatchers("/api/v1/web/auth/users/**", "/api/v1/web/auth/users").hasRole("SUPER_ADMIN")
                // Web Application Authenticated Endpoints
                .requestMatchers(
                    "/api/v1/web/auth/me",
                    "/api/v1/web/auth/change-password"
                ).authenticated()

                // Mobile Application Authenticated Endpoints
                .requestMatchers("/api/v1/auth/me").authenticated()
                .requestMatchers("/api/v1/auth/register-captain").hasRole("VESSEL_OPERATOR")
                .requestMatchers("/api/v1/auth/captains", "/api/v1/auth/captains/**").hasRole("VESSEL_OPERATOR")
                .requestMatchers("/api/v1/auth/register-agent").hasRole("EXPORTER")
                .requestMatchers("/api/v1/auth/agents").hasRole("ADMIN")
                .requestMatchers("/api/v1/auth/exporters/*/agents").hasAnyRole("EXPORTER", "ADMIN")

                // Mobile Application & Common Public Endpoints
                .requestMatchers(
                    "/api/v1/auth/**",
                    "/api/v1/auth/mobile-otp/**",
                    "/api/v1/auth/email-otp/**",
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html"
                ).permitAll()

                // Stakeholder Management & Verification Endpoints (Reviewed by Web Super Admin and MPEDA Officer)
                .requestMatchers("/api/v1/user-management/**").hasAnyRole("SUPER_ADMIN", "MPEDA_OFFICER")
                .anyRequest().authenticated()
            );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // Allow all frontend origins safely with credentials
        configuration.setAllowedOriginPatterns(List.of("*"));

        // Allow all standard HTTP methods including preflight OPTIONS
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS", "HEAD"));

        // Allow all headers sent by browsers & HTTP clients
        configuration.setAllowedHeaders(Arrays.asList(
                "Authorization",
                "Content-Type",
                "Accept",
                "Origin",
                "Access-Control-Request-Method",
                "Access-Control-Request-Headers",
                "X-Requested-With",
                "Cache-Control"
        ));

        // Expose Authorization and custom headers so frontend JavaScript can read tokens
        configuration.setExposedHeaders(Arrays.asList(
                "Authorization",
                "Access-Control-Allow-Origin",
                "Access-Control-Allow-Credentials"
        ));

        // Allow cookies and authorization credentials
        configuration.setAllowCredentials(true);

        // Cache preflight OPTIONS responses for 1 hour to optimize performance
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
