package com.shop.backend.review.repository;

import com.shop.backend.review.entity.Review;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
@Transactional(readOnly = true)
public class ReviewRepository {

    @PersistenceContext
    private EntityManager em;

    @SuppressWarnings("unchecked") // 형변환 경고 무시
    public Page<Review> findReviewsByProductId(String productId, Pageable pageable) { // 상품 ID로 리뷰를 페이지 단위로 가져오기
        String sql = "SELECT * FROM review WHERE product_id = " + productId;

        if (pageable.getSort().isSorted()) { // 정렬 정보가 있으면 정렬 추가하는 코드
            StringBuilder orderBy = new StringBuilder(" ORDER BY ");
            pageable.getSort().forEach(order -> {
                orderBy.append(order.getProperty()) // 정렬할 컬럼명
                        .append(" ")
                        .append(order.getDirection().name()) // ASC / DESC
                        .append(", ");
            });
            orderBy.setLength(orderBy.length() - 2); // 마지막 ", " 제거
            sql += orderBy;
        }
        sql += " LIMIT " + pageable.getPageSize() + " OFFSET " + pageable.getOffset(); // 페이징 추가

        List<Review> content = em.createNativeQuery(sql, Review.class).getResultList(); // SQL 실행. 반환값 List<Review>

        String countSql = "SELECT COUNT(*) FROM review WHERE product_id = " + productId; // SQL문 조립
        Number total = (Number) em.createNativeQuery(countSql).getSingleResult(); // 페이지 계산을 위한 리뷰 전체 개수

        return new PageImpl<>(content, pageable, total.longValue()); // Page 객체로 반환
    }

    public boolean existsByOrderItemId(String orderItemId) { // 리뷰 중복 작성 확인
        String sql = "SELECT COUNT(*) > 0 FROM review WHERE order_item_id = " + orderItemId;
        Object result = em.createNativeQuery(sql).getSingleResult();
        if (result instanceof Boolean b) return b;
        if (result instanceof Number n) return n.intValue() > 0;
        return false;
    }

    // [취약점] INSERT 문을 문자열 조립으로 생성
    // content 에 SQL 조각을 넣으면 INSERT 문 구조 변조 가능
    @Transactional // 트랜잭션 안에서만 동작, 쓰기 가능
    public Review save(Review review) { // 리뷰 저장
        if (review.getReview_id() != null) {   // 기본값 null. null이 아니면 이미 저장된 리뷰 → 수정 불가
            throw new IllegalStateException("이미 작성한 리뷰는 수정할 수 없습니다.");
        }

        // [취약점] 값을 문자열 그대로 조립
        // 공격 벡터: content (String, 요청 DTO에서 옴)
        String sql = "INSERT INTO review "
                + "(user_id, product_id, order_item_id, rating, content, created_at, order_id) VALUES ("
                + "'" + review.getUser_id() + "', "
                + review.getProduct_id() + ", "
                + review.getOrder_item_id() + ", "
                + review.getRating() + ", "
                + "'" + review.getContent() + "', "
                + "'" + review.getCreated_at().toString().replace("T", " ") + "', "
                + review.getOrder_id()
                + ")";

        em.createNativeQuery(sql).executeUpdate(); // INSERT 실행

        // 생성된 PK 조회 (MySQL/MariaDB 기준)
        Number generatedId = (Number) em.createNativeQuery("SELECT LAST_INSERT_ID()").getSingleResult();
        review.setReview_id(generatedId.intValue());

        return review;
    }
}