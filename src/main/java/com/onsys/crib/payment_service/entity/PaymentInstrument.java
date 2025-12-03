package com.onsys.crib.payment_service.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

@Data
@Entity
@Table(name = "payment_instruments")
public class PaymentInstrument {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    private Long userId;
    private String instrumentToken; // payment_token or instrument id from CyberSource
    private String cardBrand;
    private String last4;
    private Integer expiryMonth;
    private Integer expiryYear;
    private boolean active = true;
    private Instant createdAt = Instant.now();
}
