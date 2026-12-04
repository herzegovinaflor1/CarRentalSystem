package com.rental.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "cars")
public class Car {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "car_seq")
    @SequenceGenerator(name = "car_seq", sequenceName = "car_seq", allocationSize = 1)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "uuid", nullable = false, updatable = false, unique = true)
    private UUID uuid;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private CarType type;

    @Column(name = "model", nullable = false)
    private String model;

    @Column(name = "daily_rate", nullable = false)
    private BigDecimal dailyRate;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "characteristics", nullable = false)
    private Map<String, String> characteristics = new LinkedHashMap<>();

    @OneToMany(mappedBy = "car", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CarAdditional> additionals = new ArrayList<>();

    protected Car() {
    }

    public Car(String code, CarType type, String model, BigDecimal dailyRate) {
        Objects.requireNonNull(code, "Car code must not be null");
        Objects.requireNonNull(type, "Car type must not be null");
        Objects.requireNonNull(model, "Car model must not be null");
        Objects.requireNonNull(dailyRate, "Daily rate must not be null");
        if (code.isBlank()) {
            throw new IllegalArgumentException("Car code must not be blank");
        }
        this.uuid = UUID.randomUUID();
        this.type = type;
        this.model = model;
        this.dailyRate = dailyRate;
    }

    public void addCharacteristic(String key, String value) {
        characteristics.put(key, value);
    }

    public void addAdditional(String key, String value, BigDecimal price) {
        additionals.add(new CarAdditional(this, key, value, price));
    }

    public Long getId() {
        return id;
    }

    public UUID getUuid() {
        return uuid;
    }

    public CarType getType() {
        return type;
    }

    public String getModel() {
        return model;
    }

    public BigDecimal getDailyRate() {
        return dailyRate;
    }

    public Map<String, String> getCharacteristics() {
        return characteristics;
    }

    public List<CarAdditional> getAdditionals() {
        return additionals;
    }
}
