package com.rental.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record CreateReservationRequest(
        @Schema(description = "UUID of the specific car to reserve, as returned by GET /cars/availability", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @NotNull(message = "Car UUID is required")
        UUID carUuid,

        @Schema(description = "UUIDs of the selected add-ons for this car (optional)")
        List<UUID> additionIds,

        @Schema(description = "Desired pickup date and time (ISO-8601)", example = "2026-12-15T10:00:00")
        @NotNull(message = "Start date and time are required")
        LocalDateTime startDateTime,

        @Schema(description = "Number of rental days", example = "3", minimum = "1")
        @Min(value = 1, message = "Rental duration must be at least 1 day")
        int days,

        @Schema(description = "Customer details for this booking")
        @NotNull(message = "Customer details are required")
        @Valid
        CustomerRequest customer
) {

    public record CustomerRequest(
            @Schema(description = "Customer email address", example = "jane.doe@example.com")
            @NotBlank(message = "Email is required")
            @Email(message = "Email must be valid")
            String email,

            @Schema(description = "Customer first name", example = "Jane")
            @NotBlank(message = "Name is required")
            String name,

            @Schema(description = "Customer surname", example = "Doe")
            @NotBlank(message = "Surname is required")
            String surname,

            @Schema(description = "Customer country", example = "USA")
            @NotBlank(message = "Country is required")
            String country,

            @Schema(description = "Customer phone number", example = "+1-202-555-0176")
            @NotBlank(message = "Phone number is required")
            String phoneNumber
    ) {
    }
}
