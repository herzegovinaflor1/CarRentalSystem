package com.rental.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "reservations", indexes = {
        @Index(name = "idx_reservation_car_status", columnList = "car_id, status")
})
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "reservation_seq")
    @SequenceGenerator(name = "reservation_seq", sequenceName = "reservation_seq", allocationSize = 1)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "uuid", nullable = false, updatable = false)
    private UUID uuid = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "car_id", nullable = false, updatable = false)
    private Car car;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private String customerId;

    @Convert(converter = ReservationAdditionListConverter.class)
    @Column(name = "additions", nullable = false, columnDefinition = "CLOB")
    private List<ReservationAddition> additions = List.of();

    @Embedded
    private CustomerData customerData;

    @Embedded
    private TimeRange timeRange;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ReservationStatus status;

    @Column(name = "car_price", nullable = false, updatable = false)
    private BigDecimal carPrice;

    @Column(name = "additions_price", nullable = false, updatable = false)
    private BigDecimal additionsPrice;

    @Column(name = "total_price", nullable = false, updatable = false)
    private BigDecimal totalPrice;

    protected Reservation() {
    }

    public Reservation(
            Car car,
            String customerId,
            List<CarAdditional> additions,
            CustomerData customerData,
            TimeRange timeRange,
            BigDecimal carPrice
    ) {
        this.car = Objects.requireNonNull(car, "Car must not be null");
        this.customerId = Objects.requireNonNull(customerId, "Customer ID must not be null");
        if (customerId.isBlank()) {
            throw new IllegalArgumentException("Customer ID must not be blank");
        }
        this.additions = additions == null ? List.of() : additions.stream().map(ReservationAddition::snapshotOf).toList();
        this.customerData = Objects.requireNonNull(customerData, "Customer data must not be null");
        this.timeRange = Objects.requireNonNull(timeRange, "Time range must not be null");
        this.status = ReservationStatus.ACTIVE;
        this.carPrice = Objects.requireNonNull(carPrice, "Car price must not be null");
        this.additionsPrice = this.additions.stream()
                .map(ReservationAddition::price)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        this.totalPrice = this.carPrice.add(this.additionsPrice);
    }

    public boolean isActive() {
        return this.status == ReservationStatus.ACTIVE;
    }

    public static Reservation cancellationEventOf(Reservation activeReservation) {
        if (!activeReservation.isActive()) {
            throw new IllegalStateException("Reservation is already cancelled");
        }
        Reservation cancellationEvent = new Reservation();
        cancellationEvent.uuid = activeReservation.uuid;
        cancellationEvent.car = activeReservation.car;
        cancellationEvent.customerId = activeReservation.customerId;
        cancellationEvent.additions = activeReservation.additions;
        cancellationEvent.customerData = activeReservation.customerData;
        cancellationEvent.timeRange = activeReservation.timeRange;
        cancellationEvent.status = ReservationStatus.CANCELLED;
        cancellationEvent.carPrice = activeReservation.carPrice;
        cancellationEvent.additionsPrice = activeReservation.additionsPrice;
        cancellationEvent.totalPrice = activeReservation.totalPrice;
        return cancellationEvent;
    }

    public Long getId() {
        return id;
    }

    public UUID getUuid() {
        return uuid;
    }

    public Car getCar() {
        return car;
    }

    public String getCustomerId() {
        return customerId;
    }

    public List<ReservationAddition> getAdditions() {
        return additions;
    }

    public CustomerData getCustomerData() {
        return customerData;
    }

    public TimeRange getTimeRange() {
        return timeRange;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public BigDecimal getCarPrice() {
        return carPrice;
    }

    public BigDecimal getAdditionsPrice() {
        return additionsPrice;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }
}
