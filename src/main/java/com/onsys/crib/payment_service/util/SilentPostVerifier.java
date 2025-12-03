package com.onsys.crib.payment_service.util;

import org.springframework.util.MultiValueMap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class SilentPostVerifier {

    public static boolean verify(MultiValueMap<String, String> form, String secretKey) {
        String signedFieldNames = form.getFirst("signed_field_names");
        String signature = form.getFirst("signature");
        if (signedFieldNames == null || signature == null) return false;

        List<String> fields = Arrays.stream(signedFieldNames.split(",")).map(String::trim).collect(Collectors.toList());
        List<String> parts = new ArrayList<>();
        for (String f : fields) {
            String v = form.getFirst(f);
            if (v == null) v = "";
            parts.add(f + "=" + v);
        }
        String dataToSign = String.join(",", parts);
        try {
            String computed = SecureAcceptanceSigner.computeHmacBase64(secretKey, dataToSign);
            // Basic normalization
            return constantTimeEquals(normalize(signature), normalize(computed));
        } catch (Exception ex) {
            return false;
        }
    }

    private static String normalize(String s) {
        if (s == null) return null;
        return s.trim().replaceAll("\\s+", "");
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        if (a.length() != b.length()) return false;
        int res = 0;
        for (int i = 0; i < a.length(); i++) res |= a.charAt(i) ^ b.charAt(i);
        return res == 0;
    }
}