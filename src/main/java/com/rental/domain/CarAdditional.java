package com.rental.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "car_additionals")
public class CarAdditional {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "car_additional_seq")
    @SequenceGenerator(name = "car_additional_seq", sequenceName = "car_additional_seq", allocationSize = 1)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "uuid", nullable = false, updatable = false, unique = true)
    private UUID uuid = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "car_id", nullable = false)
    private Car car;

    @Column(name = "additional_key", nullable = false)
    private String key;

    @Column(name = "additional_value", nullable = false)
    private String value;

    @Column(name = "additional_price", nullable = false)
    private BigDecimal price;

    protected CarAdditional() {
    }

    public CarAdditional(Car car, String key, String value, BigDecimal price) {
        this.car = Objects.requireNonNull(car, "Car must not be null");
        this.key = Objects.requireNonNull(key, "Key must not be null");
        this.value = Objects.requireNonNull(value, "Value must not be null");
        this.price = Objects.requireNonNull(price, "Price must not be null");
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

    public String getKey() {
        return key;
    }

    public String getValue() {
        return value;
    }

    public BigDecimal getPrice() {
        return price;
    }
}
