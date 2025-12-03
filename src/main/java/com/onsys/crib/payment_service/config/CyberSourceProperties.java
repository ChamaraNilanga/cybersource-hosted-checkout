package com.onsys.crib.payment_service.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.cybersource")
public class CyberSourceProperties {
    private String hostedCheckoutUrl;
    private String accessKey;
    private String profileId;
    private String secretKey;
    private String merchantId;
    private String returnUrl;
    private String silentPostUrl;
    private String paymentsApiBase;
    private String apiKeyId;
    private String apiSecret;
}
