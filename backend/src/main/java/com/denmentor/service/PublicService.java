package com.denmentor.service;

import com.denmentor.dto.publicapi.PublicDtos;
import com.denmentor.dto.subscription.SubscriptionDtos;
import com.denmentor.entity.ContactInquiry;
import com.denmentor.entity.PlatformSetting;
import com.denmentor.entity.SubscriptionPlan;
import com.denmentor.repository.ContactInquiryRepository;
import com.denmentor.repository.PlatformSettingRepository;
import com.denmentor.repository.SubscriptionPlanRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PublicService {

    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final PlatformSettingRepository platformSettingRepository;
    private final ContactInquiryRepository contactInquiryRepository;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public List<SubscriptionDtos.PlanResponse> getActivePlans() {
        return subscriptionPlanRepository.findAllByActiveTrueOrderBySortOrderAsc().stream()
                .map(this::toPlanResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PublicDtos.PlatformInfoResponse getPlatformInfo() {
        Map<String, String> settings = platformSettingRepository.findAll().stream()
                .collect(Collectors.toMap(PlatformSetting::getSettingKey, PlatformSetting::getSettingValue));
        return PublicDtos.PlatformInfoResponse.builder()
                .platformName(settings.getOrDefault("PLATFORM_NAME", "Den Mentor"))
                .supportEmail(settings.getOrDefault("SUPPORT_EMAIL", "support@denmentor.com"))
                .supportPhone(settings.getOrDefault("SUPPORT_PHONE", "+91 98765 43210"))
                .gstPercentage(settings.getOrDefault("GST_PERCENTAGE", "18"))
                .build();
    }

    @Transactional
    public ContactInquiry submitContactInquiry(PublicDtos.ContactRequest req) {
        ContactInquiry inquiry = new ContactInquiry();
        inquiry.setFullName(req.getFullName().trim());
        inquiry.setEmail(req.getEmail().trim().toLowerCase());
        inquiry.setPhone(req.getPhone());
        inquiry.setClinicName(req.getClinicName());
        inquiry.setBranchesCount(req.getBranchesCount() == null ? 1 : req.getBranchesCount());
        inquiry.setMessage(req.getMessage().trim());
        inquiry.setStatus("NEW");
        return contactInquiryRepository.save(inquiry);
    }

    public SubscriptionDtos.PlanResponse toPlanResponse(SubscriptionPlan plan) {
        List<String> features;
        try {
            features = objectMapper.readValue(plan.getFeaturesJson(), new TypeReference<>() {});
        } catch (Exception ex) {
            features = Collections.emptyList();
        }
        return SubscriptionDtos.PlanResponse.builder()
                .id(plan.getId())
                .code(plan.getCode())
                .name(plan.getName())
                .tagline(plan.getTagline())
                .description(plan.getDescription())
                .monthlyPriceInr(plan.getMonthlyPriceInr())
                .yearlyPriceInr(plan.getYearlyPriceInr())
                .maxBranches(plan.getMaxBranches())
                .maxStaffPerBranch(plan.getMaxStaffPerBranch())
                .patientMobileAppEnabled(plan.isPatientMobileAppEnabled())
                .doctorPatientChatEnabled(plan.isDoctorPatientChatEnabled())
                .xrayDocumentVaultEnabled(plan.isXrayDocumentVaultEnabled())
                .followupRemindersEnabled(plan.isFollowupRemindersEnabled())
                .staffPermissionsEnabled(plan.isStaffPermissionsEnabled())
                .prioritySupportEnabled(plan.isPrioritySupportEnabled())
                .features(features)
                .popular(plan.isPopular())
                .active(plan.isActive())
                .sortOrder(plan.getSortOrder())
                .build();
    }
}

