package com.shop.backend.seller.product.repository;

import com.shop.backend.global.common.CommonFunction;
import com.shop.backend.seller.product.dto.SellerProductRequest;
import com.shop.backend.seller.product.dto.SellerProductResponse;
import com.shop.backend.seller.product.dto.SellerProductUpdateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Statement;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class SellerProductRepository {
    private final JdbcTemplate jdbcTemplate;
    private final CommonFunction cf;

    // 상품 등록 (S-02) — 생성된 product_id 반환
    public Long insertProduct(SellerProductRequest req, String sellerId, String thumbnailUrl) {
        int discountRate = (req.getDiscount_rate() != null) ? req.getDiscount_rate() : 0;
        String storageType = (req.getStorage_type() != null) ? req.getStorage_type().name() : "ROOM";

        String sql = ("INSERT INTO product (seller_id, category_id, name, price, discount_rate, stock, "
                + "storage_type, origin, description, thumbnail, status) "
                + "VALUES ('%s', %d, '%s', %d, %d, %d, '%s', %s, %s, '%s', 'PENDING')").formatted(
                sellerId, req.getCategory_id(), req.getName(), req.getPrice(), discountRate, req.getStock(),
                storageType, cf.q(req.getOrigin()), cf.q(req.getDescription()), thumbnailUrl);

        KeyHolder keyHolder = new GeneratedKeyHolder();
        int rows = jdbcTemplate.update(con -> con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS), keyHolder);
        if (rows <= 0 || keyHolder.getKey() == null) {
            return null;
        }
        return keyHolder.getKey().longValue();
    }

    // 상세 이미지 저장 (S-02) — product_image 테이블
    public void insertImages(Long productId, List<String> urls) {
        for (int i = 0; i < urls.size(); i++) {
            String sql = ("INSERT INTO product_image (product_id, url, sort_order) VALUES (%d, '%s', %d)")
                    .formatted(productId, urls.get(i), i);
            jdbcTemplate.update(sql);
        }
    }

    public boolean lockEditableProduct(Long productId, String sellerId) {
        return !jdbcTemplate.queryForList("""
                SELECT product_id FROM product
                WHERE product_id = ? AND seller_id = ? AND status <> 'WITHDRAWN'
                FOR UPDATE
                """, Long.class, productId, sellerId).isEmpty();
    }

    // 상품 수정 (S-02)
    public void updateProduct(Long productId, String sellerId, SellerProductUpdateRequest req, String thumbnailUrl) {
        String storageType = req.getStorage_type() == null ? null : req.getStorage_type().name();

        String sql = ("UPDATE product SET category_id = COALESCE(%s, category_id), name = COALESCE(%s, name), "
                + "price = COALESCE(%s, price), discount_rate = COALESCE(%s, discount_rate), stock = COALESCE(%s, stock), "
                + "storage_type = COALESCE(%s, storage_type), origin = COALESCE(%s, origin), "
                + "description = COALESCE(%s, description), thumbnail = COALESCE(%s, thumbnail) "
                + "WHERE product_id = %d AND seller_id = %s").formatted(
                req.getCategory_id(), cf.q(req.getName()), req.getPrice(), req.getDiscount_rate(), req.getStock(),
                cf.q(storageType), cf.q(req.getOrigin()), cf.q(req.getDescription()), cf.q(thumbnailUrl),
                productId, cf.q(sellerId));

        jdbcTemplate.update(sql);
    }

    // 수정 시 기존 이미지 삭제 (S-02)
    public void deleteImages(Long productId) {
        jdbcTemplate.update("DELETE FROM product_image WHERE product_id=%d".formatted(productId));
    }

    // 내 상품 목록 (S-11)
    public List<SellerProductResponse> getMyProducts(String sellerId, String status, String keyword, int page) {
        String sql = "SELECT product_id, name, price, discount_rate, stock, status, thumbnail, created_at "
                + "FROM product WHERE seller_id = " + cf.q(sellerId) + " ";
        if (status == null || status.isBlank()) {
            sql += "AND status <> 'WITHDRAWN' ";
        } else {
            sql += "AND status = " + cf.q(status) + " ";
        }
        if (keyword != null) {
            sql += "AND name LIKE '%" + keyword + "%' ";
        }
        sql += "ORDER BY created_at DESC LIMIT 20 OFFSET " + ((Math.max(1, page) - 1L) * 20);

        return jdbcTemplate.query(sql, (rs, i) ->
                SellerProductResponse.builder()
                        .product_id(rs.getLong("product_id"))
                        .name(rs.getString("name"))
                        .price(rs.getInt("price"))
                        .discount_rate(rs.getInt("discount_rate"))
                        .stock(rs.getInt("stock"))
                        .status(rs.getString("status"))
                        .thumbnail(rs.getString("thumbnail"))
                        .created_at(rs.getString("created_at"))
                        .build());
    }

    // 상품 삭제
    public boolean withdrawProduct(Long productId, String sellerId) {
        String sql = ("UPDATE product SET status = 'WITHDRAWN' WHERE product_id = %d AND seller_id = %s")
                .formatted(productId, cf.q(sellerId));
        return jdbcTemplate.update(sql) > 0;
    }
}
