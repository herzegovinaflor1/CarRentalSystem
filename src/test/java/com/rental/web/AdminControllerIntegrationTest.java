package com.rental.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rental.repository.CarRepository;
import com.rental.web.dto.CreateReservationRequest;
import com.rental.web.dto.ReservationResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full-stack integration tests for the admin-only endpoints, kept separate from the
 * customer-facing {@link CarRentalControllerIntegrationTest} to mirror the controller split.
 * Uses its own date-window block (year 2033) so it never collides with the other
 * controller's test data, even though both share one Spring context and H2 database.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AdminControllerIntegrationTest {

    private static final String SEDAN_MODEL = "Toyota Camry";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CarRepository carRepository;

    private UUID carUuidForModel(String model) {
        return carRepository.findAll().stream()
                .filter(car -> car.getModel().equals(model))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Seed car not found: " + model))
                .getUuid();
    }

    private ReservationResponse createReservation(LocalDateTime start) throws Exception {
        var request = new CreateReservationRequest(
                carUuidForModel(SEDAN_MODEL),
                List.of(),
                start,
                3,
                new CreateReservationRequest.CustomerRequest(
                        "jane.doe@example.com", "Jane", "Doe", "USA", "+1-202-555-0176"
                )
        );
        String body = mockMvc.perform(post("/api/v1/car/reservation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readValue(body, ReservationResponse.class);
    }

    @Test
    void listsAReservationCreatedThroughTheCustomerFacingEndpoint() throws Exception {
        var created = createReservation(LocalDateTime.of(2033, 1, 10, 10, 0));

        mockMvc.perform(get("/api/v1/admin/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.reservationId == '" + created.reservationId() + "')].status")
                        .value(contains("ACTIVE")));
    }

    @Test
    void reflectsCancellationAsAStatusChangeRatherThanRemovingTheReservation() throws Exception {
        var created = createReservation(LocalDateTime.of(2033, 2, 10, 10, 0));

        mockMvc.perform(delete("/api/v1/car/reservations/{id}", created.reservationId()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/admin/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.reservationId == '" + created.reservationId() + "')].status")
                        .value(contains("CANCELLED")));
    }
}
