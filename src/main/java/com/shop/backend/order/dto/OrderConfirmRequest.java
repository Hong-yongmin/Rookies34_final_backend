package com.shop.backend.order.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderConfirmRequest { // POST /api/orders/confirm
    private Long order_id;
    private String payment_id;   // createOrder 응답으로 받은 결제 식별자 (DB에는 저장하지 않음)
    private String tx_id;        // 포트원 거래 ID (검증에는 payment_id 사용)
}
