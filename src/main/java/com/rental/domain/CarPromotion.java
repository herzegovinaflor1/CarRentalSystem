package com.rental.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "car_promotions")
public class CarPromotion {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "car_promotion_seq")
    @SequenceGenerator(name = "car_promotion_seq", sequenceName = "car_promotion_seq", allocationSize = 1)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "uuid", nullable = false, updatable = false, unique = true)
    private UUID uuid = UUID.randomUUID();

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "car_id", nullable = false, unique = true)
    private Car car;

    @Column(name = "partner_name", nullable = false)
    private String partnerName;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "discount_percent")
    private BigDecimal discountPercent;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    protected CarPromotion() {
    }

    public CarPromotion(Car car, String partnerName, String description, BigDecimal discountPercent) {
        this.car = Objects.requireNonNull(car, "Car must not be null");
        this.partnerName = Objects.requireNonNull(partnerName, "Partner name must not be null");
        this.description = Objects.requireNonNull(description, "Description must not be null");
        this.discountPercent = discountPercent;
    }

    public String offerText() {
        return partnerName + ": " + description;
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

    public String getPartnerName() {
        return partnerName;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getDiscountPercent() {
        return discountPercent;
    }

    public boolean isActive() {
        return active;
    }
}
