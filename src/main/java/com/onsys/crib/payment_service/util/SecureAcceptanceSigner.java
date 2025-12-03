package com.onsys.crib.payment_service.util;

import com.onsys.crib.payment_service.config.CyberSourceProperties;

import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class SecureAcceptanceSigner {

    public static final DateTimeFormatter ISO = DateTimeFormatter.ISO_INSTANT;


    public static LinkedHashMap<String,String> buildBaseFields(String accessKey, String profileId,
                                                               String transactionType, String referenceNumber,
                                                               String amount, String currency, String customerId,
                                                               String returnUrl, String silentPostUrl) {
        LinkedHashMap<String,String> m = new LinkedHashMap<>();
        String txnUuid = UUID.randomUUID().toString();
        String signedDateTime = OffsetDateTime.now().format(ISO);
        m.put("unsigned_field_names", "");
        m.put("access_key", accessKey);
        m.put("profile_id", profileId);
        m.put("transaction_uuid", txnUuid);
        m.put("signed_date_time", signedDateTime);
        m.put("locale", "en");
        m.put("transaction_type", transactionType);
        m.put("reference_number", referenceNumber);
        m.put("currency", currency == null ? "LKR" : currency);
        m.put("amount", amount == null ? "0.00" : amount);
        // signed_field_names - the order here determines the signing string order
        String signedFieldNames = String.join(",",
                "access_key",
                "profile_id",
                "transaction_uuid",
                "signed_field_names",
                "unsigned_field_names",
                "signed_date_time",
                "locale",
                "transaction_type",
                "reference_number",
                "amount",
                "currency"
//                "customer_id",
//                "payment_tokenization",
//                "payment_method"
//                "override_custom_cancel_page",
//                "silent_post_url"
        );
        m.put("signed_field_names", signedFieldNames);
//        m.put("payment_method", "card");

//        m.put("customer_id", customerId == null ? "" : customerId);
//        m.put("payment_tokenization", "true");

//        m.put("override_custom_receipt_page", returnUrl == null ? "" : returnUrl);
//        m.put("override_custom_cancel_page", returnUrl == null ? "" : returnUrl);
//        m.put("silent_post_url", silentPostUrl == null ? "" : silentPostUrl);

        return m;
    }

    private static String getUTCtime() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        Date newDate = new Date();
        return sdf.format(new Date());
    }

    public static String buildDataToSign(LinkedHashMap<String,String> orderedMap) {
        String signedFieldsCsv = orderedMap.get("signed_field_names");
        List<String> signedFieldNames = Arrays.stream(signedFieldsCsv.split(","))
                .map(String::trim).toList();

        List<String> parts = new ArrayList<>();
        for (String field : signedFieldNames) {
            String value;
            if ("signed_field_names".equals(field)) {
                value = signedFieldsCsv;
            } else {
                value = orderedMap.getOrDefault(field, "");
            }
            parts.add(field + "=" + value);
        }
        return String.join(",", parts);
    }

    public static String computeHmacBase64(String secretKey, String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        mac.init(keySpec);
        byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(raw);
    }

    public static String generateSignatureFromParams(String keyString,
                                                     String signatureParams) throws InvalidKeyException, NoSuchAlgorithmException {
        byte[] decodedKey = Base64.getDecoder().decode(keyString);
        SecretKey originalKey = new SecretKeySpec(decodedKey, 0, decodedKey.length, "HmacSHA256");
        Mac hmacSha256 = Mac.getInstance("HmacSHA256");
        hmacSha256.init(originalKey);
        hmacSha256.update(signatureParams.getBytes());
        byte[] HmachSha256DigestBytes = hmacSha256.doFinal();
        return Base64.getEncoder().encodeToString(HmachSha256DigestBytes);}

    public static Map<String, String> generatePaymentFormData(
            String orderId,
            BigDecimal amount,
            String currency,
            String customerEmail,
            String customerName,
            boolean createToken, CyberSourceProperties props) {

        Map<String, String> params = new LinkedHashMap<>();

        // CRITICAL: Add parameters in the exact order they will be signed
        params.put("access_key", props.getAccessKey());
        params.put("profile_id", props.getProfileId());
        params.put("transaction_uuid", UUID.randomUUID().toString());
        params.put("signed_date_time", getCurrentTimestamp());
        params.put("locale", "en");
        params.put("transaction_type", createToken ? "authorization,create_payment_token" : "authorization");
        params.put("reference_number", orderId);
        params.put("amount", String.format("%.2f", amount)); // Ensure 2 decimal places
        params.put("currency", currency);

        // Customer information
        params.put("bill_to_email", customerEmail);
        String[] nameParts = customerName.split(" ", 2);
        params.put("bill_to_forename", nameParts[0]);
        params.put("bill_to_surname", nameParts.length > 1 ? nameParts[1] : nameParts[0]);

        // Add override URLs - these must be included in signature
        params.put("override_custom_receipt_page", "serverUrl" + "/api/payment/response");
        params.put("override_custom_cancel_page", "serverUrl" + "/api/payment/cancel");

        // Build the signed_field_names from the keys we've added
        String signedFieldNames = String.join(",", params.keySet());
        params.put("signed_field_names", signedFieldNames);
        params.put("unsigned_field_names", ""); // Empty but must be present

        // Generate signature AFTER all fields are added
        String signature = generateSignature(params, signedFieldNames,props);
        params.put("signature", signature);

        // Log for debugging
        System.out.println("=== Payment Form Data ===");
        params.forEach((key, value) -> System.out.println(key + " = " + value));
        System.out.println("=========================");

        return params;
    }

    /**
     * Generate HMAC SHA256 signature for secure acceptance
     */
    private static String generateSignature(Map<String, String> params, String signedFieldNames,CyberSourceProperties props) {
        try {
            StringBuilder dataToSign = new StringBuilder();
            String[] fields = signedFieldNames.split(",");

            // Build the data to sign string
            for (int i = 0; i < fields.length; i++) {
                String fieldName = fields[i].trim();
                String fieldValue = params.get(fieldName);

                if (fieldValue == null) {
                    fieldValue = "";
                }

                dataToSign.append(fieldName).append("=").append(fieldValue);

                // Add comma between fields, but not after the last one
                if (i < fields.length - 1) {
                    dataToSign.append(",");
                }
            }

            System.out.println("Data to sign: " + dataToSign.toString());

            // Generate HMAC-SHA256 signature
            Mac sha256HMAC = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(
                    props.getSecretKey().getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );
            sha256HMAC.init(secretKey);

            byte[] hash = sha256HMAC.doFinal(dataToSign.toString().getBytes(StandardCharsets.UTF_8));
            String signature = Base64.getEncoder().encodeToString(hash);

            System.out.println("Generated signature: " + signature);

            return signature;

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate signature", e);
        }
    }

    /**
     * Verify signature from Cybersource response
     */
    public boolean verifySignature(Map<String, String> params,CyberSourceProperties props) {
        try {
            String receivedSignature = params.get("signature");
            String signedFieldNames = params.get("signed_field_names");

            Map<String, String> paramsForSignature = new LinkedHashMap<>();
            for (String field : signedFieldNames.split(",")) {
                paramsForSignature.put(field, params.get(field));
            }

            String calculatedSignature = generateSignature(paramsForSignature, signedFieldNames,props);

            return receivedSignature.equals(calculatedSignature);

        } catch (Exception e) {
            return false;
        }
    }

    private static String getCurrentTimestamp() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf.format(new Date());
    }
}

