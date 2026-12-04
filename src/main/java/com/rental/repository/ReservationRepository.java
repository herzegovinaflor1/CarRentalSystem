package com.rental.repository;

import com.rental.domain.CarType;
import com.rental.domain.Reservation;
import com.rental.domain.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @Query("""
            SELECT r FROM Reservation r
            WHERE r.uuid = :uuid
              AND r.id = (SELECT MAX(r2.id) FROM Reservation r2 WHERE r2.uuid = :uuid)
            """)
    Optional<Reservation> findByUuid(@Param("uuid") UUID uuid);

    @Query("""
            SELECT r FROM Reservation r
            WHERE r.car.id = :carId
              AND r.status = :status
              AND r.id = (SELECT MAX(r2.id) FROM Reservation r2 WHERE r2.uuid = r.uuid)
              AND r.timeRange.start < :requestedEnd
              AND r.timeRange.end > :requestedStart
            """)
    List<Reservation> findOverlappingReservationsForCar(
            @Param("carId") Long carId,
            @Param("status") ReservationStatus status,
            @Param("requestedStart") LocalDateTime requestedStart,
            @Param("requestedEnd") LocalDateTime requestedEnd
    );

    @Query("""
            SELECT r FROM Reservation r
            JOIN FETCH r.car
            WHERE r.id = (SELECT MAX(r2.id) FROM Reservation r2 WHERE r2.uuid = r.uuid)
            ORDER BY r.timeRange.start ASC
            """)
    List<Reservation> findAllWithCar();
}
