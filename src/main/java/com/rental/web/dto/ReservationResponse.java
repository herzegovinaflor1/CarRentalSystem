package com.rental.web.dto;

import com.rental.domain.CarType;
import com.rental.domain.CustomerData;
import com.rental.domain.Reservation;
import com.rental.domain.ReservationAddition;
import com.rental.domain.ReservationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ReservationResponse(
        @Schema(description = "Unique reservation ID")
        UUID reservationId,

        @Schema(description = "Reserved vehicle UUID")
        UUID carUuid,

        @Schema(description = "Vehicle model", example = "Toyota Camry")
        String carModel,

        @Schema(description = "Vehicle category", example = "SEDAN")
        CarType carType,

        @Schema(description = "UUIDs of the selected add-ons")
        List<UUID> additionIds,

        @Schema(description = "Pickup date and time")
        LocalDateTime startDateTime,

        @Schema(description = "Return date and time")
        LocalDateTime endDateTime,

        @Schema(description = "Current status of the reservation")
        ReservationStatus status,

        @Schema(description = "Price of the car rental itself (after any duration discount)")
        BigDecimal carPrice,

        @Schema(description = "Total price of the selected add-ons")
        BigDecimal additionsPrice,

        @Schema(description = "Total price of the reservation (car price + add-ons price)")
        BigDecimal totalPrice,

        @Schema(description = "Customer details for this booking")
        CustomerResponse customer
) {
    public static ReservationResponse from(Reservation reservation) {
        return new ReservationResponse(
                reservation.getUuid(),
                reservation.getCar().getUuid(),
                reservation.getCar().getModel(),
                reservation.getCar().getType(),
                reservation.getAdditions().stream().map(ReservationAddition::uuid).toList(),
                reservation.getTimeRange().getStart(),
                reservation.getTimeRange().getEnd(),
                reservation.getStatus(),
                reservation.getCarPrice(),
                reservation.getAdditionsPrice(),
                reservation.getTotalPrice(),
                CustomerResponse.from(reservation.getCustomerData())
        );
    }

    public record CustomerResponse(String email, String name, String surname, String country, String phoneNumber) {
        public static CustomerResponse from(CustomerData data) {
            return new CustomerResponse(
                    data.getEmail(),
                    data.getFirstName(),
                    data.getLastName(),
                    data.getCountry(),
                    data.getPhoneNumber()
            );
        }
    }
}
