package com.cinepass.apigateway.config;

import com.cinepass.apigateway.filter.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // ==== AUTH SERVICE (No JWT Required) =====
                .route("auth-service", r -> r
                        .path("/auth/**")
                        .filters(f -> f
                                .stripPrefix(1)
                        )
                        .uri("lb://AUTH-SERVICE")
                )

                // ===== MOVIE SERVICE (JWT Required) =====
                .route("movie-service", r -> r
                        .path("/api/movies/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter)
                        )
                        .uri("lb://MOVIE-SERVICE")
                )

                // ===== BOOKING SERVICE (JWT Required) =====
                .route("booking-service", r -> r
                        .path("/api/bookings/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter)
                        )
                        .uri("lb://BOOKING-SERVICE")
                )
                .build();
    }
}
