package com.cinepass.movieservice.service;

import com.cinepass.movieservice.entity.Movie;
import com.cinepass.movieservice.entity.Showtime;
import com.cinepass.movieservice.repository.MovieRepository;
import com.cinepass.movieservice.repository.ShowtimeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MovieService {

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private ShowtimeRepository showtimeRepository;

    public List<Movie> getAllMovies() {
        return movieRepository.findAll();
    }

    public Movie getMovieById(Long id) {
        return movieRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Movie not found"));
    }

    public Movie createMovie(Movie movie) {
        return movieRepository.save(movie);
    }

    public Showtime addShowtime(Long movieId, Showtime showtime) {
        Movie movie = getMovieById(movieId);
        showtime.setMovie(movie);
        return showtimeRepository.save(showtime);
    }

    public List<Showtime> getShowtimesByMovie(Long movieId) {
        return showtimeRepository.findByMovieId(movieId);
    }

    public Showtime getShowtimeById(Long showtimeId) {
        return showtimeRepository.findById(showtimeId)
                .orElseThrow(() -> new RuntimeException("Showtime not found"));
    }

    @Transactional
    public Showtime deductSeats(Long showtimeId, Integer seatsToBook) {
        Showtime showtime = getShowtimeById(showtimeId);
        if (showtime.getAvailableSeats() < seatsToBook) {
            throw new RuntimeException("Not enough seats available. Available: " + showtime.getAvailableSeats());
        }
        showtime.setAvailableSeats(showtime.getAvailableSeats() - seatsToBook);
        return showtimeRepository.save(showtime);
    }
}
