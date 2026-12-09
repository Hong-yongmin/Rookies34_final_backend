package com.shop.backend.review.repository;

import com.shop.backend.review.entity.ReviewImage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class ReviewImageRepository {

    private final JdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager em;

    public List<ReviewImage> findByReviewIds(List<Integer> reviewIds) {
        if (reviewIds == null || reviewIds.isEmpty()) {
            return List.of();
        }
        StringBuilder inClause = new StringBuilder();
        for (int i = 0; i < reviewIds.size(); i++) {
            if (i > 0) inClause.append(", ");
            inClause.append(reviewIds.get(i));
        }
        String sql = "SELECT * FROM review_image WHERE review_id IN (" + inClause + ") ORDER BY image_id ASC";
        return jdbcTemplate.query(sql, (rs, row) -> {
            ReviewImage image = new ReviewImage();
            image.setImage_id(rs.getInt("image_id"));
            image.setReview_id(rs.getInt("review_id"));
            image.setUrl(rs.getString("url"));   // ← image_url → url
            return image;
        });
    }

    // [추가] 서비스에서 호출하는 saveAll
    @Transactional
    public void saveAll(List<ReviewImage> images) {
        for (ReviewImage image : images) {
            // 바인딩 제거 — 문자열 조립 INSERT
            String sql = "INSERT INTO review_image (review_id, url) VALUES ("
                    + image.getReview_id() + ", '" + image.getUrl() + "')";
            jdbcTemplate.update(sql);
        }
    }
}