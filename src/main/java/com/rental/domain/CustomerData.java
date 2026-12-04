package com.rental.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;

/**
 * Sensitive data under GDPR: personally identifiable customer information collected
 * at booking time. Kept as its own embeddable attribute so it can be reasoned about,
 * access-controlled and purged independently of the rest of the reservation.
 */
@Embeddable
public class CustomerData {

    @Column(name = "customer_email", nullable = false)
    private String email;

    @Column(name = "customer_first_name", nullable = false)
    private String firstName;

    @Column(name = "customer_last_name", nullable = false)
    private String lastName;

    @Column(name = "customer_country", nullable = false)
    private String country;

    @Column(name = "customer_phone_number", nullable = false)
    private String phoneNumber;

    protected CustomerData() {
    }

    public CustomerData(String email, String firstName, String lastName, String country, String phoneNumber) {
        this.email = Objects.requireNonNull(email, "Email must not be null");
        this.firstName = Objects.requireNonNull(firstName, "First name must not be null");
        this.lastName = Objects.requireNonNull(lastName, "Last name must not be null");
        this.country = Objects.requireNonNull(country, "Country must not be null");
        this.phoneNumber = Objects.requireNonNull(phoneNumber, "Phone number must not be null");
    }

    public String getEmail() {
        return email;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getCountry() {
        return country;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }
}
