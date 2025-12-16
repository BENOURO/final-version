package com.example.booking.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RideDto {
    private String id;
    private String driverId;
    private LocalDate departureDate;
    private Integer availableSeats;
    private Integer totalSeats;
    private Double pricePerSeat;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
