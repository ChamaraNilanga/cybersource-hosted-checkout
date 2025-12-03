package com.onsys.crib.payment_service.repository;

import com.onsys.crib.payment_service.entity.PaymentInstrument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentInstrumentRepository extends JpaRepository<PaymentInstrument, Long> {
    List<PaymentInstrument> findByUserIdAndActiveTrue(Long userId);
    Optional<PaymentInstrument> findByInstrumentToken(String token);
}