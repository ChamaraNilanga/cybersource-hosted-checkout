package com.onsys.crib.payment_service.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;


@RestController
@RequestMapping("/api/v1/payment")
public class HostedCheckoutController {

    // Replace with your sandbox credentials from the Business Center
    private static final String PROFILE_ID = "";
    private static final String ACCESS_KEY = "";
    private static final String SECRET_KEY = "";
    private static final String HOSTED_CHECKOUT_URL = "https://testsecureacceptance.cybersource.com/pay";
    private static final DateTimeFormatter CYBERSOURCE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'")
                    .withZone(ZoneOffset.UTC);

    @PostMapping("/create-session")
    public ResponseEntity<Map<String,Object>> createHostedCheckoutSession() {
        // 1. Build the base parameters map
        Map<String, String> params = new LinkedHashMap<>();
        SecureRandom random = new SecureRandom();

        String signedDateTime = CYBERSOURCE_FORMATTER.format(Instant.now());
        // 2. ADD PARAMETERS IN THE CORRECT, REQUIRED ORDER
        //    The order here MUST match the order in 'signed_field_names'
        params.put("access_key", ACCESS_KEY);
        params.put("profile_id", PROFILE_ID);
        params.put("transaction_uuid", UUID.randomUUID().toString());
        params.put("signed_field_names", ""); // Placeholder, set in step 3
        params.put("unsigned_field_names", "");
        params.put("locale", "en");
        params.put("transaction_type", "authorization,create_payment_token");
        String timeStamp = String.valueOf(System.currentTimeMillis());
        String uniqueRef = "TEST-ORD-" + timeStamp.substring(7) + "-" + random.nextInt(9999);
        params.put("reference_number", uniqueRef);
        params.put("amount", "0.00");
        params.put("currency", "LKR");
        params.put("signed_date_time", signedDateTime);
//        params.put("card_type_selection_indicator", "1");
//        params.put("override_custom_receipt_page", "https://testsecureacceptance.cybersource.com/silent/orderConfirmation");
//        params.put("override_custom_cancel_page", "https://testsecureacceptance.cybersource.com/silent/orderDeclined");
        params.put("payment_method","card");

        params.put("bill_to_forename", "cham");
        params.put("bill_to_surname", "doe");
        params.put("bill_to_email", "john.doe@example.com");
        params.put("bill_to_address_line1", "123 Test St");
        params.put("bill_to_address_city", "Rathnapura");
        params.put("bill_to_address_country", "LK");
//        params.put("bill_to_address_postal_code", "10001");

        // --- CRITICAL: Field to specify who provides card data ---
        // This tells CyberSource the UI will collect card details, not your initial POST.
        params.put("skip_decision_manager", "true");
        // 3. BUILD 'signed_field_names' FROM THE MAP KEYS (maintains order)
        String signedFieldNames = String.join(",", params.keySet());
        params.put("signed_field_names", signedFieldNames); // Update the map

        // 4. GENERATE SIGNATURE using the ordered map and field list
        String signature = generateSignature(params, signedFieldNames);
        params.put("signature", signature);

        // 5. Prepare final response for frontend
        Map<String, Object> response = new HashMap<>();
        response.put("redirectUrl", "https://testsecureacceptance.cybersource.com/pay");
        response.put("params", params);

        return ResponseEntity.ok(response);
    }

    private String generateSignature(Map<String, String> params, String signedFieldNames) {
        try {
            // Create string to sign: "field1=value1,field2=value2,..."
            List<String> keyValuePairs = new ArrayList<>();
            for (String fieldName : signedFieldNames.split(",")) {
                keyValuePairs.add(fieldName + "=" + params.get(fieldName));
            }
            String dataToSign = String.join(",", keyValuePairs);

            // Debug: PRINT THIS. It must match CyberSource's expected string.
            System.out.println("Data to sign: " + dataToSign);

            // Generate HMAC-SHA256 signature
            javax.crypto.spec.SecretKeySpec secretKeySpec = new javax.crypto.spec.SecretKeySpec(
                    SECRET_KEY.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256");
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(secretKeySpec);
            byte[] rawHmac = mac.doFinal(dataToSign.getBytes(java.nio.charset.StandardCharsets.UTF_8));

            String signature = java.util.Base64.getEncoder().encodeToString(rawHmac);
            System.out.println("Generated Signature: " + signature); // Debug print
            return signature;

        } catch (Exception e) {
            throw new RuntimeException("Signature generation failed", e);
        }
    }
    // Helper method to generate the HMAC-SHA256 signature
    private String signData(Map<String, String> params) {
        try {
            // Create the data string to sign
            String signedFieldNames = params.get("signed_field_names");
            List<String> fieldNames = Arrays.asList(signedFieldNames.split(","));
            String data = fieldNames.stream()
                    .map(name -> name + "=" + params.getOrDefault(name, ""))
                    .collect(Collectors.joining(","));

            SecretKeySpec secretKeySpec = new SecretKeySpec(SECRET_KEY.getBytes(), "HmacSHA256");
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(secretKeySpec);
            byte[] rawHmac = mac.doFinal(data.getBytes());
            return Base64.getEncoder().encodeToString(rawHmac);

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate signature", e);
        }
    }

    // Simple request DTO
    public static class SessionRequest {
        private Double amount;
        // getters and setters
        public Double getAmount() { return amount; }
        public void setAmount(Double amount) { this.amount = amount; }
    }
}
