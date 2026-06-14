package com.cinepass.bookingservice.service;

import com.cinepass.bookingservice.client.MovieClient;
import com.cinepass.bookingservice.dto.BookingRequest;
import com.cinepass.bookingservice.dto.ShowtimeDTO;
import com.cinepass.bookingservice.entity.Booking;
import com.cinepass.bookingservice.repository.BookingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BookingService {

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private MovieClient movieClient;

    @Transactional
    public Booking createBooking(BookingRequest request, String username, String roles) {
        // Step 1: Query showtime details from movie-service
        ShowtimeDTO showtime = movieClient.getShowtimeById(request.getShowtimeId(), username, roles);

        if (showtime == null) {
            throw new RuntimeException("Showtime not found for ID: " + request.getShowtimeId());
        }

        // Step 2: Validate seats availability
        if (showtime.getAvailableSeats() < request.getSeatsToBook()) {
            throw new RuntimeException("Not enough seats available. Requested: " 
                    + request.getSeatsToBook() + ", Available: " + showtime.getAvailableSeats());
        }

        // Step 3: Call movie-service to deduct seats
        movieClient.deductSeats(request.getShowtimeId(), request.getSeatsToBook(), username, roles);

        // Step 4: Calculate total cost and save booking transaction
        double totalCost = showtime.getPrice() * request.getSeatsToBook();

        Booking booking = Booking.builder()
                .username(username)
                .showtimeId(request.getShowtimeId())
                .seatsBooked(request.getSeatsToBook())
                .totalCost(totalCost)
                .build();

        return bookingRepository.save(booking);
    }

    public List<Booking> getBookingsByUser(String username) {
        return bookingRepository.findByUsername(username);
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }
}
