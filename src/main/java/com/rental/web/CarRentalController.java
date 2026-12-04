package com.rental.web;

import com.rental.domain.CarType;
import com.rental.service.CarRentalFacade;
import com.rental.web.dto.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "Car Rental", description = "Operations for checking fleet availability and managing car reservations")
public class CarRentalController {

    private final CarRentalFacade rentalFacade;

    public CarRentalController(CarRentalFacade rentalFacade) {
        this.rentalFacade = rentalFacade;
    }

    @Operation(
            summary = "Check available cars for a given type and period",
            description = """
                    The result is a point-in-time snapshot: other customers may book a car in the meantime,
                    "so clients must not cache it beyond validUntil and must treat POST /reservations as the source of truth.
                    """
    )
    @GetMapping("/car/reservation")
    public ResponseEntity<AvailabilityResponse> checkReservations(
            @Parameter(description = "Car category", example = "SEDAN")
            @RequestParam CarType carType,

            @Parameter(description = "Pickup date/time (ISO-8601)", example = "2026-12-15T10:00:00")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDateTime,

            @Parameter(description = "Rental duration in days", example = "3")
            @RequestParam @Min(1) @Max(31) int days
    ) {
        AvailabilityResponse body = rentalFacade.checkAvailability(carType, startDateTime, days);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .header(HttpHeaders.EXPIRES, "0")
                .body(body);
    }

    @Operation(
            summary = "Create a new car reservation",
            description = "Reserves a specific car (identified by UUID, as returned by GET /cars/availability) for the " +
                    "given start time and duration in days, with optional add-ons. The booking is made on behalf of " +
                    "the public profile, so no customer ID is required - customer contact details are collected inline " +
                    "and stored separately as the reservation's sensitive data. Each reservation is persisted as an " +
                    "immutable, append-only record and is never updated in place."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Reservation successfully created"),
            @ApiResponse(responseCode = "400", description = "Invalid input (e.g., past date, days < 1, or unknown add-on)"),
            @ApiResponse(responseCode = "409", description = "The requested car is not available for the selected dates")
    })
    @PostMapping("/car/reservation")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse createReservation(
            @Valid @RequestBody CreateReservationRequest request
    ) {
        return rentalFacade.createReservation(request);
    }

    @Operation(
            summary = "Cancel an existing reservation",
            description = "Cancels a reservation by appending a new CANCELLED event record for it, leaving the " +
                    "original record untouched, and frees the vehicle for other bookings."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reservation cancelled"),
            @ApiResponse(responseCode = "400", description = "Reservation is already cancelled"),
            @ApiResponse(responseCode = "404", description = "Reservation not found")
    })
    @DeleteMapping("/car/reservations/{id}")
    public ReservationResponse cancelReservation(@PathVariable UUID id) {
        return rentalFacade.cancelReservation(id);
    }
}
