package com.rental.web;

import com.rental.service.CarRentalFacade;
import com.rental.web.dto.ReservationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin", description = "Administrative operations, separate from the public customer-facing API")
public class AdminController {

    private final CarRentalFacade rentalFacade;

    public AdminController(CarRentalFacade rentalFacade) {
        this.rentalFacade = rentalFacade;
    }

    @Operation(summary = "List all reservations")
    @GetMapping("/reservations")
    public List<ReservationResponse> listReservations() {
        return rentalFacade.getAllReservations().stream()
                .map(ReservationResponse::from)
                .toList();
    }
}
