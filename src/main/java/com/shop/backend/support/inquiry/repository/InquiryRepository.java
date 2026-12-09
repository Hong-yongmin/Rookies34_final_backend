package com.shop.backend.support.inquiry.repository;

import com.shop.backend.support.inquiry.entity.Inquiry;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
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
@Transactional(readOnly = true)
public class InquiryRepository {

    @PersistenceContext
    private EntityManager em;

    @SuppressWarnings("unchecked")
    public Page<Inquiry> findAllForAdmin(Pageable pageable) {
        String sql = "SELECT * FROM cs_inquiry ORDER BY created_at DESC, inquiry_id DESC"
                + " LIMIT " + pageable.getPageSize() + " OFFSET " + pageable.getOffset();
        List<Inquiry> content = em.createNativeQuery(sql, Inquiry.class).getResultList();

        Number total = (Number) em.createNativeQuery("SELECT COUNT(*) FROM cs_inquiry").getSingleResult();
        return new PageImpl<>(content, pageable, total.longValue());
    }

    // [취약점] userId 문자열 그대로 삽입
    @SuppressWarnings("unchecked")
    public List<Inquiry> findInquiriesByUserId(String userId, Pageable pageable) {
        String sql = "SELECT * FROM cs_inquiry WHERE user_id = '" + userId + "'"
                + " ORDER BY created_at DESC"
                + " LIMIT " + pageable.getPageSize() + " OFFSET " + pageable.getOffset();
        return em.createNativeQuery(sql, Inquiry.class).getResultList();
    }

    // [취약점] userId 문자열 그대로 삽입
    public long countByUserId(String userId) {
        String sql = "SELECT COUNT(*) FROM cs_inquiry WHERE user_id = '" + userId + "'";
        return ((Number) em.createNativeQuery(sql).getSingleResult()).longValue();
    }

    // [취약점] INSERT 문을 문자열 조립으로 생성
    // title, content 에 SQL 조각을 넣으면 INSERT 문 구조 변조 가능
    @Transactional
    public Inquiry save(Inquiry inquiry) {
        if (inquiry.getInquiry_id() != null) {
            throw new IllegalStateException("이미 저장된 문의는 수정할 수 없습니다.");
        }

        String sql = "INSERT INTO cs_inquiry "
                + "(user_id, category, title, content, order_id, attachment_url, created_at) VALUES ("
                + "'" + inquiry.getUser_id() + "', "
                + "'" + inquiry.getCategory().name() + "', "
                + "'" + inquiry.getTitle() + "', "
                + "'" + inquiry.getContent() + "', "
                + (inquiry.getOrder_id() == null ? "NULL" : inquiry.getOrder_id()) + ", "
                + (inquiry.getAttachment_url() == null ? "NULL" : "'" + inquiry.getAttachment_url() + "'") + ", "
                + "'" + inquiry.getCreated_at().toString().replace("T"," ") + "'"
                + ")";

        em.createNativeQuery(sql).executeUpdate();

        // 생성된 PK 를 조회해서 반환 (MySQL 기준)
        Number generatedId = (Number) em.createNativeQuery("SELECT LAST_INSERT_ID()").getSingleResult();
        inquiry.setInquiry_id(generatedId.intValue());
        return inquiry;
    }

    public Optional<Inquiry> findById(Integer inquiryId) {
        return Optional.ofNullable(em.find(Inquiry.class, inquiryId));
    }
}