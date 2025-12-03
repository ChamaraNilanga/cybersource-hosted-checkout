package com.onsys.crib.payment_service.client;

import com.onsys.crib.payment_service.config.CyberSourceProperties;
import com.onsys.crib.payment_service.util.HttpSignatureUtil;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

@Component
public class CyberSourcePaymentsClient {

//    private final WebClient webClient;
//    private final CyberSourceProperties props;
//
//    public CyberSourcePaymentsClient(CyberSourceProperties props, WebClient.Builder builder) {
//        this.props = props;
//        this.webClient = builder.baseUrl(props.getPaymentsApiBase()).build();
//    }
//
//    public Map<String,Object> chargeWithToken(String token, String amount, String currency, String reference) throws Exception {
//        Map<String,Object> orderInfo = Map.of("amountDetails", Map.of("totalAmount", amount, "currency", currency));
//        Map<String,Object> paymentInfo = Map.of("tokenizedCard", Map.of("transactionType", "1", "token", token));
//        Map<String,Object> request = Map.of(
//                "clientReferenceInformation", Map.of("code", reference),
//                "processingInformation", Map.of("capture", true),
//                "paymentInformation", paymentInfo,
//                "orderInformation", orderInfo
//        );
//
//        String path = "/pts/v2/payments";
//        String body = com.fasterxml.jackson.databind.json.JsonMapper.builder().build().writeValueAsString(request);
//
//        // Build signature headers
//        var headers = HttpSignatureUtil.buildSignatureHeaders(props.getApiSecret(), props.getApiKeyId(), "post", path, "api.cybersource.com", props.getMerchantId(), body);
//
//        Mono<Map> resp = webClient.post()
//                .uri(path)
//                .contentType(MediaType.APPLICATION_JSON)
//                .accept(MediaType.APPLICATION_JSON)
//                .headers(h -> {
//                    h.setAll(headers);
//                })
//                .bodyValue(body)
//                .retrieve()
//                .bodyToMono(Map.class);
//
//        return resp.block();
//    }
}

