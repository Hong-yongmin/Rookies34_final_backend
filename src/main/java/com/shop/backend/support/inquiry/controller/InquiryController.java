package com.shop.backend.support.inquiry.controller;

import com.shop.backend.support.inquiry.dto.InquiryCodeResponseDto;
import com.shop.backend.support.inquiry.dto.InquiryCreateRequestDto;
import com.shop.backend.support.inquiry.dto.InquiryResponseDto;
import com.shop.backend.support.inquiry.dto.InquiryDetailResponseDto;
import com.shop.backend.support.inquiry.dto.InquiryListResponseDto;
import com.shop.backend.support.inquiry.service.InquiryService;
import com.shop.backend.support.inquiry.service.InquiryAttachmentLinkService;
import com.shop.backend.global.security.JwtAuthenticationFilter;

import lombok.RequiredArgsConstructor;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.net.MalformedURLException;

/**
 * [실습용 취약 코드]
 * userId 오버라이드 파라미터 추가 → SQL Injection 재현 경로 단순화.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/inquiries")
public class InquiryController {

    private final InquiryService inquiryService;
    private final InquiryAttachmentLinkService attachmentLinkService;

    @PostMapping(consumes = "multipart/form-data")
    public InquiryCodeResponseDto createInquiry(
            @RequestAttribute(value = JwtAuthenticationFilter.MEMBER_ID, required = false) String userId,
            @ModelAttribute InquiryCreateRequestDto request
    ) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        inquiryService.createInquiry(request, userId);
        return new InquiryCodeResponseDto("ok");
    }

    // [변경] userId 오버라이드 파라미터 추가
    // [취약점] /api/inquiries?userId=x' OR '1'='1&page=1 로 Injection 재현 가능
    @GetMapping
    public InquiryListResponseDto getInquiries(
            @RequestAttribute(value = JwtAuthenticationFilter.MEMBER_ID, required = false) String userId,
            @RequestParam(name = "userId", required = false) String userIdOverride,
            @RequestParam(name = "page", defaultValue = "1") int page
    ) {
        String effectiveUserId = (userIdOverride != null && !userIdOverride.isBlank())
                ? userIdOverride
                : userId;

        if (effectiveUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }

        return inquiryService.getInquiries(effectiveUserId, page > 0 ? page - 1 : page);
    }

    @GetMapping("/{inquiryId}")
    public ResponseEntity<InquiryDetailResponseDto> getInquiryDetail(
            @RequestAttribute(value = JwtAuthenticationFilter.MEMBER_ID, required = false) String userId,
            @PathVariable Integer inquiryId
    ) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(inquiryService.getInquiryDetail(inquiryId, userId));
    }

    @GetMapping("/{inquiryId}/attachment")
    public ResponseEntity<Resource> downloadAttachment(
            @RequestAttribute(value = JwtAuthenticationFilter.MEMBER_ID, required = false) String userId,
            @PathVariable("inquiryId") Integer inquiryId,
            @RequestParam(name = "download_token", required = false) String downloadToken
    ) throws MalformedURLException {

        String owner = userId == null ? attachmentLinkService.getOwner(inquiryId, downloadToken) : userId;
        Path filePath = inquiryService.getInquiryAttachment(inquiryId, owner);

        Resource resource = new UrlResource(filePath.toUri());

        String filename = filePath.getFileName().toString();

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(filename, StandardCharsets.UTF_8)
                                .build()
                                .toString()
                )
                .body(resource);
    }
}