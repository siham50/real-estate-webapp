package com.realestate.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "booking_attempts", uniqueConstraints = @UniqueConstraint(columnNames = {"client_id", "property_id"}))
@Getter
@Setter
public class BookingAttempt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "client_id", nullable = false)
    private Long clientId;
    @Column(name = "property_id", nullable = false)
    private Long propertyId;
    @Column(nullable = false)
    private int attempts;
}
