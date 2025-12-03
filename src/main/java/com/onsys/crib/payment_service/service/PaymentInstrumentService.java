package com.onsys.crib.payment_service.service;

import com.onsys.crib.payment_service.config.CyberSourceProperties;
import com.onsys.crib.payment_service.entity.PaymentInstrument;
import com.onsys.crib.payment_service.repository.PaymentInstrumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PaymentInstrumentService {
    private final PaymentInstrumentRepository repo;


    public PaymentInstrument saveToken(Long userId, String token, String brand, String last4, Integer expMonth, Integer expYear) {
        PaymentInstrument pi = new PaymentInstrument();
        pi.setUserId(userId);
        pi.setInstrumentToken(token);
        pi.setCardBrand(brand);
        pi.setLast4(last4);
        pi.setExpiryMonth(expMonth);
        pi.setExpiryYear(expYear);
        return repo.save(pi);
    }

    public List<PaymentInstrument> listSaved(Long userId) {
        return repo.findByUserIdAndActiveTrue(userId);
    }

}
