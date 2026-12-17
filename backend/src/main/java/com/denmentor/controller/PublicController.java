package com.denmentor.controller;

import com.denmentor.common.ApiResponse;
import com.denmentor.dto.publicapi.PublicDtos;
import com.denmentor.dto.subscription.SubscriptionDtos;
import com.denmentor.entity.ContactInquiry;
import com.denmentor.service.PublicService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/public")
@RequiredArgsConstructor
public class PublicController {

    private final PublicService publicService;

    @GetMapping("/plans")
    public ResponseEntity<ApiResponse<List<SubscriptionDtos.PlanResponse>>> getPlans() {
        return ResponseEntity.ok(ApiResponse.ok(publicService.getActivePlans()));
    }

    @GetMapping("/platform-info")
    public ResponseEntity<ApiResponse<PublicDtos.PlatformInfoResponse>> getPlatformInfo() {
        return ResponseEntity.ok(ApiResponse.ok(publicService.getPlatformInfo()));
    }

    @PostMapping("/contact")
    public ResponseEntity<ApiResponse<UUID>> submitContact(@Valid @RequestBody PublicDtos.ContactRequest request) {
        ContactInquiry saved = publicService.submitContactInquiry(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Thank you! Our Den Mentor team will reach out shortly.", saved.getId()));
    }
}

