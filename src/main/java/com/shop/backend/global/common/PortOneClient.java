package com.shop.backend.global.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class PortOneClient {

    // 포트원 V2 API (application.properties에서 설정, 없으면 기본값)
    @Value("${portone.api.base-url:https://api.portone.io}")
    private String baseUrl;

    @Value("${portone.api.secret:}")
    private String apiSecret;

    private RestClient client() {
        return RestClient.builder().baseUrl(baseUrl).build();
    }

    /*
     * 결제 단건 조회 (GET /payments/{paymentId})
     * payment_id로 포트원에 실제 결제 내역을 조회한다.
     * 반환: 결제 상태와 실제 결제 금액 (조회 실패 시 null)
     * 응답 형태(요약): { "status": "PAID", "amount": { "total": 10000, ... }, ... }
     */
    @SuppressWarnings("rawtypes")
    public PaymentResult getPayment(String paymentId) {
        try {
            Map body = client().get()
                    .uri("/payments/{paymentId}", paymentId)
                    .header("Authorization", "PortOne " + apiSecret)
                    .retrieve()
                    .body(Map.class);
            if (body == null) {
                return null;
            }

            String status = (String) body.get("status");
            Integer total = null;
            Object amountObj = body.get("amount");
            if (amountObj instanceof Map<?, ?> amount && amount.get("total") instanceof Number n) {
                total = n.intValue();
            }
            return new PaymentResult(status, total);
        } catch (Exception e) {
            return null; // 네트워크 오류, 없는 결제 건 등
        }
    }

    public record PaymentResult(String status, Integer amount) {}
}
