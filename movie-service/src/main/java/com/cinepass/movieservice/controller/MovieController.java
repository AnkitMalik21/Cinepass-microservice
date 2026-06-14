package com.cinepass.movieservice.controller;

import com.cinepass.movieservice.entity.Movie;
import com.cinepass.movieservice.entity.Showtime;
import com.cinepass.movieservice.service.MovieService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/movies")
public class MovieController {

    @Autowired
    private MovieService movieService;

    // GET /movies - Available to both CUSTOMER and ADMIN
    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<List<Movie>> getAllMovies() {
        return ResponseEntity.ok(movieService.getAllMovies());
    }

    // GET /movies/{id}
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<Movie> getMovieById(@PathVariable Long id) {
        return ResponseEntity.ok(movieService.getMovieById(id));
    }

    // POST /movies - Admin only
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Movie> createMovie(@RequestBody Movie movie) {
        return ResponseEntity.ok(movieService.createMovie(movie));
    }

    // POST /movies/{movieId}/showtimes - Admin only
    @PostMapping("/{movieId}/showtimes")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Showtime> addShowtime(@PathVariable Long movieId, @RequestBody Showtime showtime) {
        return ResponseEntity.ok(movieService.addShowtime(movieId, showtime));
    }

    // GET /movies/{movieId}/showtimes - Customers & Admins
    @GetMapping("/{movieId}/showtimes")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<List<Showtime>> getShowtimesByMovie(@PathVariable Long movieId) {
        return ResponseEntity.ok(movieService.getShowtimesByMovie(movieId));
    }

    // GET /movies/showtimes/{showtimeId} - Internal/External use
    @GetMapping("/showtimes/{showtimeId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<Showtime> getShowtimeById(@PathVariable Long showtimeId) {
        return ResponseEntity.ok(movieService.getShowtimeById(showtimeId));
    }

    // PUT /movies/showtimes/{showtimeId}/deduct - Internal use (booking-service)
    @PutMapping("/showtimes/{showtimeId}/deduct")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<Showtime> deductSeats(
            @PathVariable Long showtimeId,
            @RequestParam Integer seats) {
        return ResponseEntity.ok(movieService.deductSeats(showtimeId, seats));
    }
}
