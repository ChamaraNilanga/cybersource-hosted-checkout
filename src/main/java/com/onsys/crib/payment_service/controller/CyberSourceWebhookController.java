package com.onsys.crib.payment_service.controller;

import com.onsys.crib.payment_service.config.CyberSourceProperties;
import com.onsys.crib.payment_service.service.PaymentInstrumentService;
import com.onsys.crib.payment_service.util.SilentPostVerifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping("/api/v1/cybersource")
public class CyberSourceWebhookController {

    private final PaymentInstrumentService instrumentService;
    private final CyberSourceProperties props;

    public CyberSourceWebhookController(PaymentInstrumentService instrumentService, CyberSourceProperties props) {
        this.instrumentService = instrumentService;
        this.props = props;
    }

    @PostMapping("/silent-post")
    public ResponseEntity<String> silentPost(@RequestParam MultiValueMap<String, String> form) {
        System.err.println("silent post: " + form);
        boolean ok = SilentPostVerifier.verify(form, props.getSecretKey());
        if (!ok) {
            System.err.println("Silent post signature verification failed. Incoming: " + form);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("INVALID_SIGNATURE");
        }

        String decision = Optional.ofNullable(form.getFirst("decision")).orElse("");
        if (!"ACCEPT".equalsIgnoreCase(decision)) {
            return ResponseEntity.ok("RECEIVED");
        }

        String paymentToken = form.getFirst("payment_token"); // token to be saved
        String cardType = form.getFirst("req_card_type");
        String maskedCard = form.getFirst("req_card_number");
        String expiry = form.getFirst("req_card_expiry_date");
        String customerIdStr = form.getFirst("customer_id");
        Long userId = null;
        try { userId = Long.valueOf(customerIdStr); } catch (Exception ignored) {}

        String last4 = null;
        if (maskedCard != null && maskedCard.length() >= 4) {
            last4 = maskedCard.substring(maskedCard.length() - 4);
        }

        Integer expMonth = null, expYear = null;
        if (expiry != null && expiry.length() >= 4) {
            try {
                // common format: MMYY
                int mm = Integer.parseInt(expiry.substring(0, 2));
                int yy = Integer.parseInt(expiry.substring(2, 4));
                expMonth = mm;
                expYear = 2000 + yy;
            } catch (Exception ignored) {}
        }

        if (paymentToken != null && userId != null) {
            instrumentService.saveToken(userId, paymentToken, cardType, last4, expMonth, expYear);
        } else {
            System.err.println("Missing token or userId in silent post: " + form);
        }

        return ResponseEntity.ok("RECEIVED");
    }
}