package com.onsys.crib.payment_service.controller;

import com.onsys.crib.payment_service.config.CyberSourceProperties;
import com.onsys.crib.payment_service.service.PaymentInstrumentService;
import com.onsys.crib.payment_service.util.SecureAcceptanceSigner;
import jakarta.transaction.Transaction;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;

@RestController
@RequestMapping("/api/v1")
public class CheckoutController {

    private final CyberSourceProperties props;
    private final PaymentInstrumentService instrumentService;

    public CheckoutController(CyberSourceProperties props, PaymentInstrumentService instrumentService) {
        this.props = props;
        this.instrumentService = instrumentService;
    }

    @PostMapping("/initiate")
    public ResponseEntity<Map<String,Object>> initiatePayment() {

            // Generate signed form data for secure acceptance
            Map<String, String> formData = SecureAcceptanceSigner.generatePaymentFormData(
                   "1",
                    BigDecimal.valueOf(10.00),
                    "LKR",
                    "chamaranilanga1999@gmail.com",
                    "Chamara",
                    true,props
            );

        Map<String,Object> resp = Map.of(
                "redirectUrl", props.getHostedCheckoutUrl(),
                "params", formData
        );
        return ResponseEntity.ok(resp);
    }

    public Map<String, String> generateMinimalTestRequest() {
        Map<String, String> params = new LinkedHashMap<>();

        // Minimal required fields
        params.put("access_key", props.getAccessKey());
        params.put("profile_id", props.getProfileId());
        params.put("transaction_uuid", UUID.randomUUID().toString());
        params.put("signed_date_time", getCurrentTimestamp());
        params.put("locale", "en");
        params.put("transaction_type", "authorization");
        params.put("reference_number", "TEST" + System.currentTimeMillis());
        params.put("amount", "10.00");
        params.put("currency", "USD"); // Try USD first, not LKR

        // Build signed fields
        String signedFieldNames = String.join(",", params.keySet());
        params.put("signed_field_names", signedFieldNames);
        params.put("unsigned_field_names", "");

        // Generate signature
        String signature = generateSignature(params, signedFieldNames);
        params.put("signature", signature);

        return params;
    }

    private String generateSignature(Map<String, String> params, String signedFieldNames) {
        try {
            StringBuilder dataToSign = new StringBuilder();
            String[] fields = signedFieldNames.split(",");

            for (int i = 0; i < fields.length; i++) {
                String fieldName = fields[i].trim();
                String fieldValue = params.get(fieldName);

                if (fieldValue == null) {
                    fieldValue = "";
                }

                dataToSign.append(fieldName).append("=").append(fieldValue);

                if (i < fields.length - 1) {
                    dataToSign.append(",");
                }
            }

            System.out.println("Data to sign: " + dataToSign.toString());

            Mac sha256HMAC = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(
                    props.getSecretKey().getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );
            sha256HMAC.init(secretKey);

            byte[] hash = sha256HMAC.doFinal(dataToSign.toString().getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate signature", e);
        }
    }

    private String getCurrentTimestamp() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf.format(new Date());
    }

    @GetMapping("/debug/test-form")
    public ResponseEntity<String> generateTestFormHtml() {

        Map<String, String> formData = this.generateMinimalTestRequest();

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>");
        html.append("<html><head><title>Cybersource Test</title></head><body>");
        html.append("<h2>Cybersource Payment Test Form</h2>");
        html.append("<form method='POST' action='https://testsecureacceptance.cybersource.com/pay'>");

        formData.forEach((key, value) -> {
            html.append("<input type='hidden' name='").append(key)
                    .append("' value='").append(value).append("'/>");
            html.append("<p>").append(key).append(" = ").append(value).append("</p>");
        });

        html.append("<br/><button type='submit'>Submit Payment</button>");
        html.append("</form>");
        html.append("</body></html>");

        return ResponseEntity.ok()
                .header("Content-Type", "text/html")
                .body(html.toString());
    }

    /**
     * Return JSON including redirectUrl + params.
     * The mobile app should open the redirectUrl and POST the params as form-encoded body.
     */
    @PostMapping("/hosted-checkout/initiate")
    public ResponseEntity<Map<String,Object>> initiateHostedCheckout(@RequestParam Long userId,
                                                                     @RequestParam(required=false) String amount) throws Exception {
        String reference = "ref-" + java.util.UUID.randomUUID();

        LinkedHashMap<String,String> base = SecureAcceptanceSigner.buildBaseFields(
                props.getAccessKey(),
                props.getProfileId(),
                "authorization,create_payment_token", // transaction type to create payment token
                reference,
                amount == null ? "0.00" : amount,
                "LKR",
                String.valueOf(userId),
                props.getReturnUrl(),
                props.getSilentPostUrl()
        );

        String dataToSign = SecureAcceptanceSigner.buildDataToSign(base);
        String signature = SecureAcceptanceSigner.computeHmacBase64(props.getSecretKey(), dataToSign);

        // Build response map containing redirect URL and params
        Map<String,String> params = new java.util.LinkedHashMap<>(base);
        params.put("signature", signature);

        Map<String,Object> resp = Map.of(
                "redirectUrl", props.getHostedCheckoutUrl(),
                "params", params
        );
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/cards")
    public ResponseEntity<?> listSavedCards(@RequestParam Long userId) {
        return ResponseEntity.ok(instrumentService.listSaved(userId));
    }
}
