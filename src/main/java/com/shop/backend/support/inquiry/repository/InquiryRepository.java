package com.shop.backend.support.inquiry.repository;

import com.shop.backend.support.inquiry.entity.Inquiry;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * [실습용 취약 코드]
 * JPQL @Query 바인딩을 native query 문자열 조립으로 변환.
 */
@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InquiryRepository {

    @PersistenceContext
    private EntityManager em;

    // 관리자 목록 — 파라미터 없음, 안전
    @SuppressWarnings("unchecked")
    public Page<Inquiry> findAllForAdmin(Pageable pageable) {
        String sql = "SELECT * FROM cs_inquiry ORDER BY created_at DESC, inquiry_id DESC"
                + " LIMIT " + pageable.getPageSize() + " OFFSET " + pageable.getOffset();
        List<Inquiry> content = em.createNativeQuery(sql, Inquiry.class).getResultList();

        Number total = (Number) em.createNativeQuery("SELECT COUNT(*) FROM cs_inquiry").getSingleResult();
        return new PageImpl<>(content, pageable, total.longValue());
    }

    // [취약점] userId 문자열 그대로 삽입
    // 공격 예시: userId = "x' OR '1'='1"  → 전체 문의 조회
    //           userId = "x' UNION SELECT ... -- "  → 타 테이블 추출
    @SuppressWarnings("unchecked")
    public List<Inquiry> findInquiriesByUserId(String userId, Pageable pageable) {
        String sql = "SELECT * FROM cs_inquiry WHERE user_id = '" + userId + "'"
                + " ORDER BY created_at DESC"
                + " LIMIT " + pageable.getPageSize() + " OFFSET " + pageable.getOffset();
        return em.createNativeQuery(sql, Inquiry.class).getResultList();
    }

    // [취약점] userId 문자열 그대로 삽입
    // 공격 예시: userId = "x' OR '1'='1"  → 전체 문의 개수 노출
    public long countByUserId(String userId) {
        String sql = "SELECT COUNT(*) FROM cs_inquiry WHERE user_id = '" + userId + "'";
        return ((Number) em.createNativeQuery(sql).getSingleResult()).longValue();
    }

    // JpaRepository 대체
    @Transactional
    public Inquiry save(Inquiry inquiry) {
        if (inquiry.getInquiry_id() == null) {
            em.persist(inquiry);
            return inquiry;
        }
        return em.merge(inquiry);
    }

    public Optional<Inquiry> findById(Integer inquiryId) {
        return Optional.ofNullable(em.find(Inquiry.class, inquiryId));
    }
}