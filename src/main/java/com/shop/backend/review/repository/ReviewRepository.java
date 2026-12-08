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

    @SuppressWarnings("unchecked")
    public Page<Review> findReviewsByProductId(String productId, Pageable pageable) {
        String sql = "SELECT * FROM review WHERE product_id = " + productId;

        if (pageable.getSort().isSorted()) {
            StringBuilder orderBy = new StringBuilder(" ORDER BY ");
            pageable.getSort().forEach(order -> {
                orderBy.append(order.getProperty())
                        .append(" ")
                        .append(order.getDirection().name())
                        .append(", ");
            });
            orderBy.setLength(orderBy.length() - 2);
            sql += orderBy;
        }
        sql += " LIMIT " + pageable.getPageSize() + " OFFSET " + pageable.getOffset();

        List<Review> content = em.createNativeQuery(sql, Review.class).getResultList();

        String countSql = "SELECT COUNT(*) FROM review WHERE product_id = " + productId;
        Number total = (Number) em.createNativeQuery(countSql).getSingleResult();

        return new PageImpl<>(content, pageable, total.longValue());
    }

    public boolean existsByOrderItemId(String orderItemId) {
        String sql = "SELECT COUNT(*) > 0 FROM review WHERE order_item_id = " + orderItemId;
        Object result = em.createNativeQuery(sql).getSingleResult();
        if (result instanceof Boolean b) return b;
        if (result instanceof Number n) return n.intValue() > 0;
        return false;
    }

    // [수정] review_id 가 Integer 이므로 null 체크
    @Transactional
    public Review save(Review review) {
        if (review.getReview_id() == null) {   // ← 0 → null
            em.persist(review);
            return review;
        } else {
            return em.merge(review);
        }
    }
}