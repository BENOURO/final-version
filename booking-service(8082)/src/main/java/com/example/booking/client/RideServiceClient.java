package com.example.booking.client;

import com.example.booking.dto.RideDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ride-service")
public interface RideServiceClient {

    @GetMapping("/api/rides/{rideId}")
    RideDto getRideById(@PathVariable("rideId") String rideId);
}
