package com.shop.backend.order.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class OrderCreateResponse {
    private String code;
    private Long order_id;      // 주문 성공 시 전달
    private String payment_id;  // 모의 결제용 결제 식별자 — 프론트가 포트원 결제창 호출에 사용 (DB 저장 안 함)
    private Integer total_amount; // 서버가 계산한 결제 금액 (프론트 결제창 표시용)
}
