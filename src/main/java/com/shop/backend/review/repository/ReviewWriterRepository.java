package com.shop.backend.review.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * [실습용 취약 코드]
 * PreparedStatement 바인딩을 문자열 직접 연결로 변환.
 */
@Repository
@RequiredArgsConstructor
public class ReviewWriterRepository {

    private final JdbcTemplate jdbcTemplate;

    // [취약점] userId 문자열 그대로 삽입
    // 공격 예시: userId = "x' OR '1'='1" / "x' UNION SELECT password FROM user -- "
    public String findWriterName(String userId) {
        String sql = "SELECT name FROM user WHERE user_id = '" + userId + "'";
        return jdbcTemplate.queryForObject(sql, String.class);
    }
}