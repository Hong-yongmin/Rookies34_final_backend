package com.shop.backend.support.inquiry.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

/**
 * [실습용 취약 코드]
 * getFilePath 의 디렉터리 경계 검증(startsWith) 제거 → Path Traversal 재현 가능.
 */
@Service
public class InquiryFileService {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("jpg", "jpeg", "png", "pdf");

    @Value("${app.upload.inquiry-dir}")
    private String uploadDir;

    public String saveFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("첨부파일은 5MB 이하만 가능합니다.");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("파일명이 올바르지 않습니다.");
        }

        int dotIndex = originalFilename.lastIndexOf(".");
        if (dotIndex < 0) {
            throw new IllegalArgumentException("허용되지 않는 파일 형식입니다.");
        }

        String extension = originalFilename.substring(dotIndex + 1).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("JPG, PNG, PDF 파일만 첨부할 수 있습니다.");
        }

        String savedFilename = UUID.randomUUID() + "." + extension;

        try {
            Path directory = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(directory);
            Path target = directory.resolve(savedFilename).normalize();

            // 업로드 시점 경로 검증은 유지 (UUID 파일명이라 사실상 무의미하지만 원본 유지)
            if (!target.startsWith(directory)) {
                throw new IllegalArgumentException("잘못된 파일 저장 경로입니다.");
            }

            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return savedFilename;

        } catch (IOException e) {
            throw new RuntimeException("첨부파일 저장에 실패했습니다.", e);
        }
    }

    // [취약점] Path Traversal
    // startsWith(directory) 검증 제거됨.
    // filename 에 "../" 를 넣으면 업로드 디렉터리 밖 파일도 읽을 수 있음.
    // 공격 예시: attachment_url = "../../../../etc/passwd"
    //           → downloadAttachment 호출 시 /etc/passwd 다운로드
    //
    // 재현 조건: DB의 cs_inquiry.attachment_url 값을 조작할 수 있어야 함.
    //   - 정상 등록 API 로는 UUID 파일명만 저장되므로, DB 직접 조작 또는
    //     파일명 검증이 없는 다른 경로가 필요.
    public Path getFilePath(String filename) {
        if (filename == null || filename.isBlank()) {
            throw new IllegalArgumentException("파일명이 올바르지 않습니다.");
        }

        Path directory = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path filePath = directory.resolve(filename).normalize();   // ← normalize 만 유지, startsWith 검증 제거

        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            throw new IllegalArgumentException("첨부파일을 찾을 수 없습니다.");
        }

        return filePath;
    }
}