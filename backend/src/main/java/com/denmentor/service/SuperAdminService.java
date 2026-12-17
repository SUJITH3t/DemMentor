package com.denmentor.service;

import com.denmentor.dto.admin.AdminDtos;
import com.denmentor.dto.subscription.SubscriptionDtos;
import com.denmentor.entity.ContactInquiry;
import com.denmentor.entity.Organization;
import com.denmentor.entity.Payment;
import com.denmentor.entity.PlatformSetting;
import com.denmentor.entity.Subscription;
import com.denmentor.entity.SubscriptionPlan;
import com.denmentor.entity.User;
import com.denmentor.exception.ConflictException;
import com.denmentor.exception.ResourceNotFoundException;
import com.denmentor.repository.BranchRepository;
import com.denmentor.repository.ContactInquiryRepository;
import com.denmentor.repository.OrganizationRepository;
import com.denmentor.repository.PaymentRepository;
import com.denmentor.repository.PlatformSettingRepository;
import com.denmentor.repository.SubscriptionPlanRepository;
import com.denmentor.repository.SubscriptionRepository;
import com.denmentor.repository.UserRepository;
import com.denmentor.security.AuthenticatedUser;
import com.denmentor.security.TenantAccessService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SuperAdminService {

    private final TenantAccessService tenantAccessService;
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final BranchRepository branchRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final PaymentRepository paymentRepository;
    private final PlatformSettingRepository platformSettingRepository;
    private final ContactInquiryRepository contactInquiryRepository;
    private final PublicService publicService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public AdminDtos.PlatformOverviewResponse getOverview() {
        tenantAccessService.requireSuperAdmin();
        List<User> doctors = userRepository.findAllByRole_CodeAndDeletedAtIsNullOrderByCreatedAtDesc("DOCTOR");
        List<Organization> orgs = organizationRepository.findAllByDeletedAtIsNullOrderByCreatedAtDesc();
        long totalBranches = branchRepository.countByDeletedAtIsNull();
        List<Subscription> subs = subscriptionRepository.findAllByOrderByCreatedAtDesc();
        long activeSubs = subs.stream()
                .filter(s -> "ACTIVE".equals(s.getStatus()) && (s.getExpiryDate() == null || s.getExpiryDate().isAfter(Instant.now())))
                .count();
        List<Payment> payments = paymentRepository.findAllByOrderByCreatedAtDesc();
        List<Payment> verifiedPayments = payments.stream().filter(p -> "VERIFIED".equals(p.getStatus())).toList();
        BigDecimal revenue = verifiedPayments.stream()
                .map(Payment::getAmountInr)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long openInquiries = contactInquiryRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(i -> "NEW".equals(i.getStatus()))
                .count();

        return AdminDtos.PlatformOverviewResponse.builder()
                .totalDoctors(doctors.size())
                .totalOrganizations(orgs.size())
                .totalBranches(totalBranches)
                .activeSubscriptions(activeSubs)
                .totalPaymentsVerified(verifiedPayments.size())
                .totalRevenueInr(revenue)
                .openInquiries(openInquiries)
                .build();
    }

    @Transactional(readOnly = true)
    public List<AdminDtos.DoctorOrganizationSummary> listDoctorOrganizations() {
        tenantAccessService.requireSuperAdmin();
        return organizationRepository.findAllByDeletedAtIsNullOrderByCreatedAtDesc().stream()
                .map(org -> {
                    User owner = org.getOwnerUser();
                    long branchCount = branchRepository.countByOrganization_IdAndDeletedAtIsNull(org.getId());
                    Optional<Subscription> subOpt = subscriptionRepository.findFirstByOrganization_IdOrderByCreatedAtDesc(org.getId());
                    return AdminDtos.DoctorOrganizationSummary.builder()
                            .doctorUserId(owner.getId())
                            .doctorName(owner.getFullName())
                            .doctorEmail(owner.getEmail())
                            .doctorPhone(owner.getPhone())
                            .doctorStatus(owner.getStatus())
                            .organizationId(org.getId())
                            .organizationName(org.getName())
                            .clinicCode(org.getClinicCode())
                            .organizationStatus(org.getStatus())
                            .branchCount(branchCount)
                            .subscriptionStatus(subOpt.map(Subscription::getStatus).orElse("NONE"))
                            .planName(subOpt.map(s -> s.getPlan().getName()).orElse("None"))
                            .subscriptionExpiry(subOpt.map(Subscription::getExpiryDate).orElse(null))
                            .createdAt(org.getCreatedAt())
                            .build();
                })
                .toList();
    }

    @Transactional
    public void updateDoctorAccountStatus(UUID doctorUserId, AdminDtos.UpdateAccountStatusRequest req) {
        tenantAccessService.requireSuperAdmin();
        String status = req.getStatus().trim().toUpperCase();
        if (!"ACTIVE".equals(status) && !"SUSPENDED".equals(status)) {
            throw new IllegalArgumentException("Status must be ACTIVE or SUSPENDED");
        }
        User doctor = userRepository.findByIdAndDeletedAtIsNull(doctorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor account not found"));
        doctor.setStatus(status);
        userRepository.save(doctor);

        organizationRepository.findByOwnerUser_IdAndDeletedAtIsNull(doctorUserId).ifPresent(org -> {
            org.setStatus(status);
            organizationRepository.save(org);
            auditLogService.log(org.getId(), null, "ADMIN_ACCOUNT_STATUS_CHANGED", "ORGANIZATION",
                    org.getId().toString(), "Organization status changed to " + status);
        });
    }

    @Transactional(readOnly = true)
    public List<SubscriptionDtos.PlanResponse> listAllPlans() {
        tenantAccessService.requireSuperAdmin();
        return subscriptionPlanRepository.findAllByOrderBySortOrderAsc().stream()
                .map(publicService::toPlanResponse)
                .toList();
    }

    @Transactional
    public SubscriptionDtos.PlanResponse createPlan(AdminDtos.UpsertPlanRequest req) {
        tenantAccessService.requireSuperAdmin();
        if (subscriptionPlanRepository.findByCodeIgnoreCase(req.getCode().trim()).isPresent()) {
            throw new ConflictException("Plan code already exists");
        }
        SubscriptionPlan plan = new SubscriptionPlan();
        applyPlanRequest(plan, req);
        plan = subscriptionPlanRepository.save(plan);
        auditLogService.log(null, null, "PLAN_CREATED", "SUBSCRIPTION_PLAN", plan.getId().toString(), plan.getName());
        return publicService.toPlanResponse(plan);
    }

    @Transactional
    public SubscriptionDtos.PlanResponse updatePlan(UUID planId, AdminDtos.UpsertPlanRequest req) {
        tenantAccessService.requireSuperAdmin();
        SubscriptionPlan plan = subscriptionPlanRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription plan not found"));
        applyPlanRequest(plan, req);
        plan = subscriptionPlanRepository.save(plan);
        auditLogService.log(null, null, "PLAN_UPDATED", "SUBSCRIPTION_PLAN", plan.getId().toString(), plan.getName());
        return publicService.toPlanResponse(plan);
    }

    @Transactional(readOnly = true)
    public List<SubscriptionDtos.PaymentResponse> listAllPayments() {
        tenantAccessService.requireSuperAdmin();
        return paymentRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(p -> SubscriptionDtos.PaymentResponse.builder()
                        .id(p.getId())
                        .organizationId(p.getOrganization().getId())
                        .organizationName(p.getOrganization().getName())
                        .planName(p.getPlan().getName())
                        .billingCycle(p.getBillingCycle())
                        .amountInr(p.getAmountInr())
                        .currency(p.getCurrency())
                        .razorpayOrderId(p.getRazorpayOrderId())
                        .razorpayPaymentId(p.getRazorpayPaymentId())
                        .status(p.getStatus())
                        .paidAt(p.getPaidAt())
                        .createdAt(p.getCreatedAt())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PlatformSetting> listSettings() {
        tenantAccessService.requireSuperAdmin();
        return platformSettingRepository.findAll();
    }

    @Transactional
    public PlatformSetting updateSetting(String key, AdminDtos.UpdateSettingRequest req) {
        AuthenticatedUser admin = tenantAccessService.requireSuperAdmin();
        PlatformSetting setting = platformSettingRepository.findById(key)
                .orElse(new PlatformSetting());
        setting.setSettingKey(key);
        setting.setSettingValue(req.getSettingValue());
        if (req.getDescription() != null) {
            setting.setDescription(req.getDescription());
        }
        setting.setUpdatedByUserId(admin.getUserId());
        return platformSettingRepository.save(setting);
    }

    @Transactional(readOnly = true)
    public List<ContactInquiry> listContactInquiries() {
        tenantAccessService.requireSuperAdmin();
        return contactInquiryRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public ContactInquiry updateInquiryStatus(UUID inquiryId, String status) {
        tenantAccessService.requireSuperAdmin();
        ContactInquiry inquiry = contactInquiryRepository.findById(inquiryId)
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry not found"));
        inquiry.setStatus(status.trim().toUpperCase());
        return contactInquiryRepository.save(inquiry);
    }

    private void applyPlanRequest(SubscriptionPlan plan, AdminDtos.UpsertPlanRequest req) {
        plan.setCode(req.getCode().trim().toUpperCase());
        plan.setName(req.getName().trim());
        plan.setTagline(req.getTagline());
        plan.setDescription(req.getDescription());
        plan.setMonthlyPriceInr(req.getMonthlyPriceInr());
        plan.setYearlyPriceInr(req.getYearlyPriceInr());
        plan.setMaxBranches(req.getMaxBranches());
        plan.setMaxStaffPerBranch(req.getMaxStaffPerBranch());
        plan.setPatientMobileAppEnabled(req.isPatientMobileAppEnabled());
        plan.setDoctorPatientChatEnabled(req.isDoctorPatientChatEnabled());
        plan.setXrayDocumentVaultEnabled(req.isXrayDocumentVaultEnabled());
        plan.setFollowupRemindersEnabled(req.isFollowupRemindersEnabled());
        plan.setStaffPermissionsEnabled(req.isStaffPermissionsEnabled());
        plan.setPrioritySupportEnabled(req.isPrioritySupportEnabled());
        plan.setPopular(req.isPopular());
        plan.setActive(req.isActive());
        plan.setSortOrder(req.getSortOrder());
        try {
            List<String> list = req.getFeatures() == null ? Collections.emptyList() : req.getFeatures();
            plan.setFeaturesJson(objectMapper.writeValueAsString(list));
        } catch (Exception ex) {
            plan.setFeaturesJson("[]");
        }
    }
}

