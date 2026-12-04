package com.rental.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rental.domain.ReservationStatus;
import com.rental.repository.CarRepository;
import com.rental.web.dto.CreateReservationRequest;
import com.rental.web.dto.ReservationResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full-stack integration tests: real Spring context, real H2-backed repositories and the
 * seeded fleet from {@code AppConfig}, driven only through the HTTP layer via MockMvc.
 * <p>
 * Each scenario that actually books a car uses its own, non-overlapping start date so that
 * tests remain independent even though they share one Spring context and one in-memory
 * database for the whole class (and, under the default test context cache, the whole run).
 */
@SpringBootTest
@AutoConfigureMockMvc
class CarRentalControllerIntegrationTest {

    private static final String SEDAN_MODEL = "Toyota Camry";
    private static final String VAN_MODEL = "Mercedes-Benz Vito";
    private static final DateTimeFormatter QUERY_PARAM_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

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

    private CreateReservationRequest reservationRequest(UUID carUuid, LocalDateTime start, int days, List<UUID> additionIds) {
        return new CreateReservationRequest(
                carUuid,
                additionIds,
                start,
                days,
                new CreateReservationRequest.CustomerRequest(
                        "jane.doe@example.com", "Jane", "Doe", "USA", "+1-202-555-0176"
                )
        );
    }

    private ReservationResponse createReservation(CreateReservationRequest request) throws Exception {
        String body = mockMvc.perform(post("/api/v1/car/reservation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readValue(body, ReservationResponse.class);
    }

    @Nested
    @DisplayName("GET /api/v1/car/reservation (availability)")
    class CheckAvailability {

        @Test
        void returnsEveryUnbookedSedanInTheFleet() throws Exception {
            var start = LocalDateTime.of(2031, 1, 10, 10, 0);

            mockMvc.perform(get("/api/v1/car/reservation")
                            .param("carType", "SEDAN")
                            .param("startDateTime", start.format(QUERY_PARAM_FORMAT))
                            .param("days", "3"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Cache-Control", "no-store"))
                    .andExpect(header().string("Pragma", "no-cache"))
                    .andExpect(jsonPath("$.carType").value("SEDAN"))
                    .andExpect(jsonPath("$.availableCount").value(3))
                    .andExpect(jsonPath("$.availableCars.length()").value(3));
        }

        @Test
        void rejectsARentalDurationLongerThanThirtyOneDays() throws Exception {
            var start = LocalDateTime.of(2031, 10, 10, 10, 0);

            mockMvc.perform(get("/api/v1/car/reservation")
                            .param("carType", "SEDAN")
                            .param("startDateTime", start.format(QUERY_PARAM_FORMAT))
                            .param("days", "32"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Invalid Request Parameter"));
        }
    }

    @Nested
    @DisplayName("POST /api/v1/car/reservation (create)")
    class CreateReservation {

        @Test
        void booksASpecificCarAndPricesItWithTheDiscountEngine() throws Exception {
            var start = LocalDateTime.of(2031, 2, 10, 10, 0);
            var carUuid = carUuidForModel(SEDAN_MODEL);

            var created = createReservation(reservationRequest(carUuid, start, 3, List.of()));

            assertThat(created.status()).isEqualTo(ReservationStatus.ACTIVE);
            assertThat(created.carUuid()).isEqualTo(carUuid);
            assertThat(created.startDateTime()).isEqualTo(start);
            assertThat(created.endDateTime()).isEqualTo(start.plusDays(3));
            // Toyota Camry is 50.00/day; a 3-day rental earns the 10% short-term discount.
            assertThat(created.carPrice()).isEqualByComparingTo("135.00");
        }

        @Test
        void rejectsOverlappingBookingsOfTheSoleVanInTheFleet() throws Exception {
            var start = LocalDateTime.of(2031, 3, 10, 10, 0);
            var vanUuid = carUuidForModel(VAN_MODEL);

            createReservation(reservationRequest(vanUuid, start, 3, List.of()));

            mockMvc.perform(post("/api/v1/car/reservation")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    reservationRequest(vanUuid, start.plusDays(1), 2, List.of()))))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.title").value("Vehicle Unavailable"));
        }

        @Test
        void returnsConflictForAnUnknownCarUuid() throws Exception {
            var start = LocalDateTime.of(2031, 4, 10, 10, 0);

            mockMvc.perform(post("/api/v1/car/reservation")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    reservationRequest(UUID.randomUUID(), start, 3, List.of()))))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.title").value("Vehicle Unavailable"));
        }

        @Test
        void rejectsAStartDateInThePast() throws Exception {
            var carUuid = carUuidForModel(SEDAN_MODEL);
            var pastStart = LocalDateTime.of(2020, 1, 1, 10, 0);

            mockMvc.perform(post("/api/v1/car/reservation")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    reservationRequest(carUuid, pastStart, 3, List.of()))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Invalid Reservation Request"));
        }

        @Test
        void rejectsAnAdditionThatIsNotOfferedByTheCar() throws Exception {
            var start = LocalDateTime.of(2031, 5, 10, 10, 0);
            var carUuid = carUuidForModel(SEDAN_MODEL);

            mockMvc.perform(post("/api/v1/car/reservation")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    reservationRequest(carUuid, start, 3, List.of(UUID.randomUUID())))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Invalid Reservation Request"));
        }

        @Test
        void rejectsAnIncompletePayloadBeforeTouchingTheFleet() throws Exception {
            var start = LocalDateTime.of(2031, 6, 10, 10, 0);
            var carUuid = carUuidForModel(SEDAN_MODEL);
            var incomplete = new CreateReservationRequest(
                    carUuid, List.of(), start, 3,
                    new CreateReservationRequest.CustomerRequest("not-an-email", "", "Doe", "USA", "+1-202-555-0176")
            );

            mockMvc.perform(post("/api/v1/car/reservation")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(incomplete)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Validation Failed"));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/car/reservations/{id} (cancel)")
    class CancelReservation {

        @Test
        void cancelsAnActiveReservation() throws Exception {
            var start = LocalDateTime.of(2031, 7, 10, 10, 0);
            var carUuid = carUuidForModel(SEDAN_MODEL);
            var created = createReservation(reservationRequest(carUuid, start, 3, List.of()));

            mockMvc.perform(delete("/api/v1/car/reservations/{id}", created.reservationId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.reservationId").value(created.reservationId().toString()))
                    .andExpect(jsonPath("$.status").value("CANCELLED"));
        }

        @Test
        void rejectsCancellingTheSameReservationTwice() throws Exception {
            var start = LocalDateTime.of(2031, 8, 10, 10, 0);
            var carUuid = carUuidForModel(SEDAN_MODEL);
            var created = createReservation(reservationRequest(carUuid, start, 3, List.of()));

            mockMvc.perform(delete("/api/v1/car/reservations/{id}", created.reservationId()))
                    .andExpect(status().isOk());

            mockMvc.perform(delete("/api/v1/car/reservations/{id}", created.reservationId()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Invalid Reservation Request"));
        }

        @Test
        void returnsNotFoundForAnUnknownReservationId() throws Exception {
            mockMvc.perform(delete("/api/v1/car/reservations/{id}", UUID.randomUUID()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.title").value("Reservation Not Found"));
        }

        @Test
        void freesUpTheCarForRebookingOnceCancelled() throws Exception {
            var start = LocalDateTime.of(2031, 9, 10, 10, 0);
            var vanUuid = carUuidForModel(VAN_MODEL);
            var created = createReservation(reservationRequest(vanUuid, start, 3, List.of()));

            mockMvc.perform(delete("/api/v1/car/reservations/{id}", created.reservationId()))
                    .andExpect(status().isOk());

            // Same van, same exact window: only possible if cancellation actually freed it up.
            mockMvc.perform(post("/api/v1/car/reservation")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    reservationRequest(vanUuid, start, 3, List.of()))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.status").value("ACTIVE"))
                    .andExpect(jsonPath("$.reservationId").value(not(created.reservationId().toString())));
        }
    }
}
