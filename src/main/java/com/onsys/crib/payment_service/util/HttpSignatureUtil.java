package com.onsys.crib.payment_service.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class HttpSignatureUtil {

    public static String digestSHA256Base64(String body) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] d = md.digest(body == null ? new byte[0] : body.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(d);
    }

    /**
     * Build signature header value.
     * @param secretKey your merchant api secret (shared key)
     * @param keyId your api key id
     * @param method lower-case http method e.g. "post"
     * @param path request path e.g. "/pts/v2/payments"
     * @param host host e.g. "api.cybersource.com"
     * @param merchantId v-c-merchant-id
     * @param body raw body string (JSON)
     * @return Map of headers to include: date, digest, signature, (and host, v-c-merchant-id)
     */
    public static Map<String,String> buildSignatureHeaders(String secretKey, String keyId,
                                                           String method, String path, String host,
                                                           String merchantId, String body) throws Exception {
        String date = ZonedDateTime.now().format(DateTimeFormatter.RFC_1123_DATE_TIME);
        String digest = "SHA-256=" + digestSHA256Base64(body);

        // canonical string
        // you can extend header list per your account's requirement
        List<String> headersToSign = Arrays.asList("(request-target)", "host", "date", "digest", "v-c-merchant-id");

        StringBuilder sb = new StringBuilder();
        // (request-target): post /pts/v2/payments
        sb.append("(request-target): ").append(method.toLowerCase()).append(" ").append(path).append("\n");
        sb.append("host: ").append(host).append("\n");
        sb.append("date: ").append(date).append("\n");
        sb.append("digest: ").append(digest).append("\n");
        sb.append("v-c-merchant-id: ").append(merchantId);

        String signingString = sb.toString();

        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] raw = mac.doFinal(signingString.getBytes(StandardCharsets.UTF_8));
        String signatureB64 = Base64.getEncoder().encodeToString(raw);

        String signatureHeader = String.format("keyid=\"%s\", algorithm=\"HmacSHA256\", headers=\"%s\", signature=\"%s\"",
                keyId, String.join(" ", headersToSign), signatureB64);

        Map<String,String> headers = new HashMap<>();
        headers.put("Date", date);
        headers.put("Digest", digest);
        headers.put("Signature", signatureHeader);
        headers.put("v-c-merchant-id", merchantId);
        headers.put("Host", host);
        return headers;
    }
}
