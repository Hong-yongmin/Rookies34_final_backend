package com.shop.backend.review.controller;

import com.shop.backend.review.dto.ReviewPageResponseDto;
import com.shop.backend.review.service.ReviewService;
import jakarta.servlet.http.HttpServletRequest;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import com.shop.backend.review.dto.ReviewCreateRequest;
import com.shop.backend.global.security.JwtAuthenticationFilter;
import com.shop.backend.global.security.JwtUtil;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * [실습용 취약 코드]
 * getReviews 의 productId 를 Integer → String 으로 변경.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService reviewService;
    private final JwtUtil jwtUtil;

    // [변경] @PathVariable("productId") Integer → String
    // [취약점] 경로 변수 productId 가 검증 없이 SQL 문자열로 삽입됨.
    // 공격 예시: GET /api/products/1%20OR%201=1/reviews
    @GetMapping("/products/{productId}/reviews")
    public ReviewPageResponseDto getReviews(
            @PathVariable("productId") String productId,
            @RequestParam(name = "page", defaultValue = "1") int page
    ) {
        return reviewService.getReviewItems(productId, page > 0 ? page - 1 : page);
    }

    @GetMapping("/me/reviews/writable")
    public Map<String, Object> getWritableReviews(
            @RequestAttribute(name = JwtAuthenticationFilter.MEMBER_ID, required = false) String userId,
            @RequestParam(name = "page", defaultValue = "1") int page
    ) {
        validateMyReviewRequest(userId, page);
        return reviewService.getWritableItems(userId, page);
    }

    @GetMapping("/me/reviews")
    public Map<String, Object> getWrittenReviews(
            @RequestAttribute(name = JwtAuthenticationFilter.MEMBER_ID, required = false) String userId,
            @RequestParam(name = "page", defaultValue = "1") int page
    ) {
        validateMyReviewRequest(userId, page);
        return reviewService.getWrittenReviews(userId, page);
    }

    private void validateMyReviewRequest(String userId, int page) {
        if (userId == null || userId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        if (page < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "페이지 번호는 1 이상이어야 합니다.");
        }
    }

    @PostMapping({"/reviews", "/products/api/reviews"})
    public ResponseEntity<Map<String, String>> createReview(
            @RequestHeader("Authorization") String authorization,
            @ModelAttribute ReviewCreateRequest request,
            HttpServletRequest servletRequest
    ) {
        try {
            if (authorization == null || !authorization.startsWith("Bearer ")) {
                throw new IllegalArgumentException("로그인이 필요합니다.");
            }

            String token = authorization.substring(7);
            String userId = jwtUtil.extractClaims(token);

            reviewService.createReviewWithValidation(request, userId, servletRequest.getContextPath());

            return ResponseEntity.ok(Map.of("code", "ok"));

        } catch (Exception e) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("code", "no"));
        }
    }
}