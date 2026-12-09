package com.shop.backend.productinquiry.dto;

import lombok.Builder;
import lombok.Getter;

// 내 상품 문의 내역 응답 (U-53) — 마이페이지, 내가 쓴 문의 목록
@Getter
@Builder
public class MyInquiryResponse {

    private Long inquiry_id;        // 상품 문의 ID
    private Long product_id;        // 상품ID
    private String product_name;   // JOIN product로 상품명
    private String title;       // 제목
    private boolean is_secret;      // 비밀글 여부
    private boolean is_answered;    // 답변 여부
    private String created_at;      // 생성 날짜
}
