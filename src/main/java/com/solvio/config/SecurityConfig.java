
package com.solvio.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Value("${solvio.cors.allowed-origins:http://localhost:5173,http://localhost:5174,http://127.0.0.1:5173,http://127.0.0.1:5174}")
    private String allowedOriginsRaw;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter>
            jwtFilterRegistration() {

        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                new FilterRegistrationBean<>();

        registration.setFilter(jwtAuthenticationFilter);
        registration.setEnabled(false);

        return registration;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        List<String> origins = Arrays.stream(allowedOriginsRaw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Origin"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())

            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            .exceptionHandling(exception -> exception

                .authenticationEntryPoint((request, response, ex) -> {
                    response.sendError(
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "Authentication required"
                    );
                })

                .accessDeniedHandler((request, response, ex) -> {
                    response.sendError(
                        HttpServletResponse.SC_FORBIDDEN,
                        "Access denied"
                    );
                })
            )

            .authorizeHttpRequests(auth -> auth

                .requestMatchers(HttpMethod.OPTIONS, "/**")
                    .permitAll()

                // Public health check for deployment monitoring
                .requestMatchers(HttpMethod.GET, "/healthz")
                    .permitAll()

                .requestMatchers("/error")
                    .permitAll()

                .requestMatchers(HttpMethod.GET, "/api/home")
                    .permitAll()

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/users/register",
                    "/api/users/login"
                ).permitAll()

                // Auth Recovery & Google OAuth
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/auth/oauth-config"
                ).permitAll()

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/forgot-password",
                    "/api/auth/reset-password",
                    "/api/auth/google"
                ).permitAll()

                .requestMatchers(HttpMethod.GET, "/api/users/me")
                    .hasAnyRole(
                        "CUSTOMER",
                        "SERVICE_PROVIDER",
                        "SELLER",
                        "OWNER",
                        "ADMIN"
                    )

                .requestMatchers(HttpMethod.PUT, "/api/users/me")
                    .hasAnyRole(
                        "CUSTOMER",
                        "SERVICE_PROVIDER",
                        "SELLER",
                        "OWNER",
                        "ADMIN"
                    )

                // Categories (public read for catalog + admin CRUD)
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/categories",
                    "/api/categories/**"
                ).permitAll()

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/categories",
                    "/api/categories/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/categories",
                    "/api/categories/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                    HttpMethod.DELETE,
                    "/api/categories",
                    "/api/categories/**"
                ).hasRole("ADMIN")

                // Providers
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/providers"
                ).hasRole("SERVICE_PROVIDER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/providers/me"
                ).hasRole("SERVICE_PROVIDER")

                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/providers/me"
                ).hasRole("SERVICE_PROVIDER")

                .requestMatchers(
                    HttpMethod.DELETE,
                    "/api/providers/me"
                ).hasRole("SERVICE_PROVIDER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/providers",
                    "/api/providers/**"
                ).hasAnyRole(
                    "CUSTOMER",
                    "SERVICE_PROVIDER",
                    "ADMIN"
                )

                // Listings
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/listings/search"
                ).hasAnyRole(
                    "CUSTOMER",
                    "SERVICE_PROVIDER",
                    "SELLER",
                    "OWNER",
                    "ADMIN"
                )

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/listings",
                    "/api/listings/**"
                ).hasAnyRole(
                    "CUSTOMER",
                    "SERVICE_PROVIDER",
                    "SELLER",
                    "OWNER",
                    "ADMIN"
                )

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/listings"
                ).hasAnyRole(
                    "SERVICE_PROVIDER",
                    "SELLER",
                    "OWNER"
                )

                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/listings/**"
                ).hasAnyRole(
                    "SERVICE_PROVIDER",
                    "SELLER",
                    "OWNER"
                )

                .requestMatchers(
                    HttpMethod.DELETE,
                    "/api/listings/**"
                ).hasAnyRole(
                    "SERVICE_PROVIDER",
                    "SELLER",
                    "OWNER"
                )

                // Service Requests
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/service-requests"
                ).hasRole("CUSTOMER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/service-requests/my-requests"
                ).hasRole("CUSTOMER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/service-requests/available"
                ).hasRole("SERVICE_PROVIDER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/service-requests/*"
                ).hasAnyRole(
                    "CUSTOMER",
                    "SERVICE_PROVIDER",
                    "ADMIN"
                )

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/service-requests"
                ).hasRole("ADMIN")

                // Quotations
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/quotations"
                ).hasRole("SERVICE_PROVIDER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/quotations/my"
                ).hasRole("SERVICE_PROVIDER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/quotations/received"
                ).hasRole("CUSTOMER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/quotations/request/**"
                ).hasRole("CUSTOMER")

                .requestMatchers(
                    HttpMethod.PATCH,
                    "/api/quotations/*/reject"
                ).hasRole("CUSTOMER")

                // Bookings
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/bookings/quotation/**"
                ).hasRole("CUSTOMER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/bookings/my"
                ).hasRole("CUSTOMER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/bookings/provider/my"
                ).hasRole("SERVICE_PROVIDER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/bookings/*"
                ).hasAnyRole(
                    "CUSTOMER",
                    "SERVICE_PROVIDER",
                    "ADMIN"
                )

                .requestMatchers(
                    HttpMethod.PATCH,
                    "/api/bookings/*/cancel"
                ).hasAnyRole("CUSTOMER", "SERVICE_PROVIDER")

                .requestMatchers(
                    HttpMethod.PATCH,
                    "/api/bookings/*/complete"
                ).hasRole("SERVICE_PROVIDER")

                .requestMatchers(
                    HttpMethod.PATCH,
                    "/api/bookings/*/status"
                ).hasAnyRole("CUSTOMER", "SERVICE_PROVIDER", "ADMIN")

                // Payments Readiness
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/payments/config"
                ).hasAnyRole("CUSTOMER", "SERVICE_PROVIDER", "ADMIN")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/payments/booking/*"
                ).hasAnyRole("CUSTOMER", "SERVICE_PROVIDER", "ADMIN")

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/payments/booking/*/initiate"
                ).hasRole("CUSTOMER")

                // Reviews
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/reviews/booking/**"
                ).hasRole("CUSTOMER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/reviews/provider/**"
                ).hasAnyRole(
                    "CUSTOMER",
                    "SERVICE_PROVIDER",
                    "ADMIN"
                )

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/reviews/my"
                ).hasRole("CUSTOMER")

                // Complaints
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/complaints/booking/**"
                ).hasRole("CUSTOMER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/complaints/my"
                ).hasRole("CUSTOMER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/complaints/provider/my"
                ).hasRole("SERVICE_PROVIDER")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/complaints/admin/all",
                    "/api/complaints/admin/status/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/complaints/admin/**"
                ).hasRole("ADMIN")

                // Notifications
                .requestMatchers(
                    "/api/notifications/**"
                ).hasAnyRole(
                    "CUSTOMER",
                    "SERVICE_PROVIDER",
                    "SELLER",
                    "OWNER",
                    "ADMIN"
                )

                // Admin
                .requestMatchers("/api/admin/**")
                    .hasRole("ADMIN")

                .requestMatchers("/api/users/**")
                    .hasRole("ADMIN")

                .anyRequest().denyAll()
            )

            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }
}
