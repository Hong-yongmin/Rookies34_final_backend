package com.shop.backend.global.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

@Component
public class FileDownloader {

    private static final String PRODUCT_URL_PREFIX = "/uploads/products/";
    private static final String LEGACY_PRODUCT_URL_PREFIX = "/backend-shop" + PRODUCT_URL_PREFIX;

    // 파일 저장 루트 (FileUploader와 동일)
    @Value("${file.upload-dir}")
    private String uploadDir;

    @Value("${file.product-upload-dir}")
    private String productUploadDir;

    /*
     * 요청한 path 의 파일을 그대로 반환한다.
     * path 가 '/'로 시작하면 절대경로, 아니면 업로드 루트(uploadDir) 기준 상대경로로 연다.
     */
    public ResponseEntity<Resource> download(String path) {
        if (path == null || path.isBlank()) {
            return ResponseEntity.notFound().build();
        }

        File file;
        String productPrefix = path.startsWith(LEGACY_PRODUCT_URL_PREFIX)
                ? LEGACY_PRODUCT_URL_PREFIX : PRODUCT_URL_PREFIX;
        if (path.startsWith(productPrefix)) {
            String filename = path.substring(productPrefix.length());
            file = Path.of(productUploadDir).resolve(filename).toFile();
        } else {
            file = path.startsWith("/") ? new File(path) : new File(uploadDir + "/" + path);
        }
        if (!file.exists() || !file.isFile()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.getName(), StandardCharsets.UTF_8).build().toString())
                .body(new FileSystemResource(file));
    }
}
