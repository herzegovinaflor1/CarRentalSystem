package com.rental.repository;

import com.rental.domain.Car;
import com.rental.domain.CarType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CarRepository extends JpaRepository<Car, Long> {

    @Lock(LockModeType.OPTIMISTIC)
    @Query("SELECT c FROM Car c WHERE c.uuid = :uuid")
    Optional<Car> findByUuidForReservation(@Param("uuid") UUID uuid);

    @Query(value = """
            SELECT c.*
            FROM cars c
            WHERE c.type = :#{#carType.name()}
              AND NOT EXISTS (
                  SELECT 1
                  FROM reservations r
                  WHERE r.car_id = c.id
                    AND r.status = 'ACTIVE'
                    AND r.start_time < :requestedEnd
                    AND r.end_time > :requestedStart
              )
            """, nativeQuery = true)
    List<Car> findAvailableCars(
            @Param("carType") CarType carType,
            @Param("requestedStart") LocalDateTime requestedStart,
            @Param("requestedEnd") LocalDateTime requestedEnd
    );
}
