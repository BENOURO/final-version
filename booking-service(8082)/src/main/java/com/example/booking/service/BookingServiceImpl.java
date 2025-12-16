package com.example.booking.service;

import com.example.booking.client.RideServiceClient;
import com.example.booking.dto.CreateBookingRequest;
import com.example.booking.dto.BookingResponse;
import com.example.booking.dto.RideDto;
import com.example.booking.entities.Booking;
import com.example.booking.enums.BookingStatus;
import com.example.booking.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final RideServiceClient rideServiceClient;

    @Override
    public BookingResponse bookRide(CreateBookingRequest request) {
        
        // Verify ride exists using Feign Client
        try {
            RideDto ride = rideServiceClient.getRideById(request.getRideId());
            if (ride == null) {
                throw new RuntimeException("Ride not found");
            }
            if (ride.getAvailableSeats() < request.getSeats()) {
                throw new RuntimeException("Not enough available seats");
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to verify ride: " + e.getMessage());
        }

        Booking booking = new Booking();
        booking.setRideId(request.getRideId());
        booking.setPassengerId(request.getPassengerId());
        booking.setSeatsBooked(request.getSeats());
        booking.setStatus(BookingStatus.PENDING);

        Booking saved = bookingRepository.save(booking);

        BookingResponse response = new BookingResponse();
        response.setBookingId(saved.getId());
        response.setRideId(saved.getRideId());
        response.setPassengerId(saved.getPassengerId());
        response.setSeatsBooked(saved.getSeatsBooked());
        response.setStatus(saved.getStatus());

        return response;
    }

    @Override
    public void cancelBooking(String bookingId, String passengerId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        if (!booking.getPassengerId().equals(passengerId)) {
            throw new RuntimeException("You cannot cancel another user's booking");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setUpdatedAt(LocalDateTime.now());

        bookingRepository.save(booking);
    }

    @Override
    public void acceptBooking(String bookingId, String driverId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        // Verify driver owns the ride using Feign Client
        try {
            System.out.println("Calling ride-service for rideId: " + booking.getRideId());
            RideDto ride = rideServiceClient.getRideById(booking.getRideId());
            System.out.println("Received ride: " + ride);
            
            if (ride == null) {
                throw new RuntimeException("Ride not found with ID: " + booking.getRideId());
            }
            
            System.out.println("Ride driverId: " + ride.getDriverId() + ", Provided driverId: " + driverId);
            
            if (!ride.getDriverId().equals(driverId)) {
                throw new RuntimeException("You are not authorized to accept this booking. Ride belongs to driver: " + ride.getDriverId());
            }
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Failed to connect to ride-service: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }

        booking.setStatus(BookingStatus.ACCEPTED);
        booking.setUpdatedAt(LocalDateTime.now());
        bookingRepository.save(booking);
    }

    @Override
    public void rejectBooking(String bookingId, String driverId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        // Verify driver owns the ride using Feign Client
        try {
            RideDto ride = rideServiceClient.getRideById(booking.getRideId());
            if (ride == null || !ride.getDriverId().equals(driverId)) {
                throw new RuntimeException("You are not authorized to reject this booking");
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to verify ride ownership: " + e.getMessage());
        }

        booking.setStatus(BookingStatus.REJECTED);
        booking.setUpdatedAt(LocalDateTime.now());
        bookingRepository.save(booking);
    }

    @Override
    public List<Booking> getBookingsByPassenger(String passengerId) {
        return bookingRepository.findByPassengerId(passengerId);
    }

    @Override
    public List<Booking> getBookingsByRide(String rideId) {
        return bookingRepository.findByRideId(rideId);
    }

    @Override
    public List<Booking> getPendingBookingsByDriver(String driverId) {
        // Get all pending bookings and filter by driver using Feign Client
        List<Booking> pendingBookings = bookingRepository.findAll().stream()
                .filter(b -> b.getStatus() == BookingStatus.PENDING)
                .collect(Collectors.toList());
        
        // Filter bookings that belong to rides owned by this driver
        return pendingBookings.stream()
                .filter(booking -> {
                    try {
                        RideDto ride = rideServiceClient.getRideById(booking.getRideId());
                        return ride != null && ride.getDriverId().equals(driverId);
                    } catch (Exception e) {
                        return false;
                    }
                })
                .collect(Collectors.toList());
    }
}
