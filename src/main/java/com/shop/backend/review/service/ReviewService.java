package com.shop.backend.review.service;

import com.shop.backend.review.repository.ReviewRepository;
import com.shop.backend.review.repository.ReviewImageRepository;
import com.shop.backend.review.repository.ReviewWriterRepository;
import com.shop.backend.review.repository.ReviewCreateRepository;

import com.shop.backend.review.entity.Review;
import com.shop.backend.review.entity.ReviewImage;

import com.shop.backend.review.dto.ReviewItemDto;
import com.shop.backend.review.dto.ReviewPageResponseDto;
import com.shop.backend.review.dto.ReviewCreateRequest;
import com.shop.backend.review.dto.WrittenReviewItem;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.transaction.annotation.Transactional;

/**
 * [실습용 취약 코드]
 * repository 들이 문자열 조립 방식으로 바뀐 데 맞춰 호출부 시그니처를 조정한 버전.
 */
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ReviewImageRepository reviewImageRepository;
    private final ReviewWriterRepository reviewWriterRepository;
    private final ReviewCreateRepository reviewCreateRepository;
    private final ReviewImageStorage reviewImageStorage;

    @Transactional(readOnly = true)
    public Map<String, Object> getWrittenReviews(String userId, int page) {
        int pageSize = 10;
        long total = reviewCreateRepository.countWrittenReviews(userId);
        var rows = reviewCreateRepository.findWrittenReviews(userId, pageSize, (page - 1L) * pageSize);
        List<Integer> reviewIds = rows.stream().map(ReviewCreateRepository.WrittenReviewRow::reviewId).toList();
        Map<Integer, List<String>> images = reviewIds.isEmpty() ? Map.of()
                : reviewImageRepository.findByReviewIds(reviewIds).stream().collect(Collectors.groupingBy(
                ReviewImage::getReview_id, Collectors.mapping(ReviewImage::getUrl, Collectors.toList())));
        List<WrittenReviewItem> reviews = rows.stream()
                .map(row -> new WrittenReviewItem(
                        row.reviewId(), row.productId(), row.productName(), row.rating(),
                        row.content(), row.createdAt(), images.getOrDefault(row.reviewId(), List.of())))
                .toList();
        return Map.of("code", "ok", "num", total, "reviews", reviews);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getWritableItems(String userId, int page) {
        int pageSize = 10;
        return Map.of(
                "code", "ok",
                "num", reviewCreateRepository.countWritableItems(userId),
                "items", reviewCreateRepository.findWritableItems(userId, pageSize, (page - 1L) * pageSize)
        );
    }

    // [변경] productId: Integer → String
    public Page<Review> getReviewsByProductId(String productId, int page) {
        PageRequest pageable = PageRequest.of(
                page, 10, Sort.by(Sort.Direction.DESC, "created_at")
        );
        return reviewRepository.findReviewsByProductId(productId, pageable);
    }

    // [변경] productId: Integer → String
    public ReviewPageResponseDto getReviewItems(String productId, int page) {
        Page<Review> reviews = getReviewsByProductId(productId, page);

        List<ReviewItemDto> reviewItems = reviews.getContent().stream()
                .map(review -> new ReviewItemDto(
                        review.getReview_id(),
                        review.getRating(),
                        review.getContent(),
                        getReviewImages(review.getReview_id()),
                        reviewWriterRepository.findWriterName(review.getUser_id()),
                        review.getCreated_at().toString()
                ))
                .toList();

        return new ReviewPageResponseDto(
                reviews.getTotalElements(),
                reviews.getTotalPages(),
                reviews.getNumber(),
                reviewItems
        );
    }

    public List<String> getReviewImages(Integer reviewId) {
        List<ReviewImage> images =
                reviewImageRepository.findByReviewIds(List.of(reviewId));

        return images.stream()
                .map(ReviewImage::getUrl)
                .toList();
    }

    public void validateOrderItem(Integer orderItemId, String userId) {
        Map<String, Object> orderItem =
                reviewCreateRepository.findOrderItem(orderItemId);

        if (!orderItem.get("user_id").toString().equals(userId)) {
            throw new IllegalArgumentException(
                    "본인이 구매한 상품만 리뷰를 작성할 수 있습니다."
            );
        }
    }

    // [변경] orderItemId: Integer → String
    public void validateDuplicateReview(String orderItemId) {
        if (reviewRepository.existsByOrderItemId(orderItemId)) {
            throw new IllegalArgumentException(
                    "이미 리뷰를 작성한 상품입니다."
            );
        }
    }

    public void validateReviewContent(Integer rating, String content) {
        if (rating == null || rating < 1 || rating > 5) {
            throw new IllegalArgumentException(
                    "별점은 1점부터 5점까지 입력할 수 있습니다."
            );
        }
        if (content == null
                || content.trim().length() < 10
                || content.length() > 1000) {
            throw new IllegalArgumentException(
                    "후기 내용은 10자 이상 1000자 이하로 입력해야 합니다."
            );
        }
    }

    public Review createReview(
            ReviewCreateRequest request,
            String userId,
            Map<String, Object> orderItem
    ) {
        Review review = new Review();

        review.setUser_id(userId);
        review.setProduct_id((Integer) orderItem.get("product_id"));
        review.setOrder_item_id(request.getOrder_item_id());
        review.setRating(request.getRating());
        review.setContent(request.getContent());
        review.setOrder_id((Integer) orderItem.get("order_id"));
        review.setCreated_at(java.time.LocalDateTime.now());

        return reviewRepository.save(review);
    }

    @Transactional
    public Review createReviewWithValidation(
            ReviewCreateRequest request,
            String userId,
            String contextPath
    ) {
        try {
            Map<String, Object> orderItem =
                    reviewCreateRepository.findOrderItem(
                            request.getOrder_item_id()
                    );

            if (!orderItem.get("user_id").toString().equals(userId)) {
                throw new IllegalArgumentException(
                        "본인이 구매한 상품만 리뷰를 작성할 수 있습니다."
                );
            }

            if (!"COMPLETED".equals(orderItem.get("status")) || "CANCELED".equals(orderItem.get("order_status"))) {
                throw new IllegalArgumentException("배송 완료된 상품만 후기를 작성할 수 있습니다.");
            }

            // [변경] String.valueOf 로 String 시그니처에 맞춤
            validateDuplicateReview(String.valueOf(request.getOrder_item_id()));

            validateReviewContent(
                    request.getRating(),
                    request.getContent()
            );

            Review review = createReview(request, userId, orderItem);
            if (request.getImages() != null) {
                var images = request.getImages().stream()
                        .filter(file -> !file.isEmpty())
                        .map(file -> {
                            ReviewImage image = new ReviewImage();
                            image.setReview_id(review.getReview_id());
                            image.setUrl(reviewImageStorage.save(file, contextPath));
                            return image;
                        })
                        .toList();
                reviewImageRepository.saveAll(images);
            }
            return review;

        } catch (EmptyResultDataAccessException e) {
            throw new IllegalArgumentException(
                    "존재하지 않는 주문 상품입니다."
            );
        }
    }
}