package com.cinepass.bookingservice.client;

import com.cinepass.bookingservice.dto.ShowtimeDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
public class MovieClient {

    @Autowired
    private WebClient.Builder webClientBuilder;

    public ShowtimeDTO getShowtimeById(Long showtimeId, String username, String roles) {
        try {
            return webClientBuilder.build()
                    .get()
                    .uri("http://movie-service/movies/showtimes/{id}", showtimeId)
                    .header("X-User-Name", username)
                    .header("X-User-Roles", roles)
                    .retrieve()
                    .bodyToMono(ShowtimeDTO.class)
                    .block();
        } catch (Exception e) {
            System.err.println("❌ Failed to fetch showtime details from movie-service: " + e.getMessage());
            throw new RuntimeException("Movie showtime service is currently unavailable or returned an error.");
        }
    }

    public void deductSeats(Long showtimeId, Integer seats, String username, String roles) {
        try {
            webClientBuilder.build()
                    .put()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("http")
                            .host("movie-service")
                            .path("/movies/showtimes/{id}/deduct")
                            .queryParam("seats", seats)
                            .build(showtimeId))
                    .header("X-User-Name", username)
                    .header("X-User-Roles", roles)
                    .retrieve()
                    .bodyToMono(Void.class)
                    .block();
        } catch (Exception e) {
            System.err.println("❌ Failed to deduct seats in movie-service: " + e.getMessage());
            throw new RuntimeException("Could not complete booking: Seat deduction failed downstream. " + e.getMessage());
        }
    }
}
