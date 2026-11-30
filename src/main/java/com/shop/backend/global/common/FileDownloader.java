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

@Component
public class FileDownloader {

    // 파일 저장 루트 (FileUploader와 동일, 없으면 /var/shop/uploads)
    @Value("${file.upload-dir:/var/shop/uploads}")
    private String uploadDir;

    /*
     * 요청한 path 의 파일을 그대로 반환한다.
     * path 가 '/'로 시작하면 절대경로, 아니면 업로드 루트(uploadDir) 기준 상대경로로 연다.
     * ⚠️ 경로 검증 없음 — 디렉터리 트래버설(경로 조작) 진단 포인트
     *    예) ?path=/etc/passwd , ?path=cert/../../../../etc/passwd
     */
    public ResponseEntity<Resource> download(String path) {
        if (path == null || path.isBlank()) {
            return ResponseEntity.notFound().build();
        }

        File file = path.startsWith("/") ? new File(path) : new File(uploadDir + "/" + path);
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
