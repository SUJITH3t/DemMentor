package com.denmentor.service;

import com.denmentor.dto.branch.BranchDtos;
import com.denmentor.entity.Branch;
import com.denmentor.entity.BranchService;
import com.denmentor.entity.BranchStaff;
import com.denmentor.entity.DentalService;
import com.denmentor.entity.Organization;
import com.denmentor.entity.OrganizationUser;
import com.denmentor.entity.Permission;
import com.denmentor.entity.Role;
import com.denmentor.entity.Subscription;
import com.denmentor.entity.User;
import com.denmentor.exception.ConflictException;
import com.denmentor.exception.ResourceNotFoundException;
import com.denmentor.exception.SubscriptionRequiredException;
import com.denmentor.repository.BranchRepository;
import com.denmentor.repository.BranchServiceRepository;
import com.denmentor.repository.BranchStaffRepository;
import com.denmentor.repository.DentalServiceRepository;
import com.denmentor.repository.OrganizationUserRepository;
import com.denmentor.repository.PermissionRepository;
import com.denmentor.repository.RoleRepository;
import com.denmentor.repository.UserRepository;
import com.denmentor.security.AuthenticatedUser;
import com.denmentor.security.TenantAccessService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BranchManagementService {

    private final TenantAccessService tenantAccessService;
    private final BranchRepository branchRepository;
    private final BranchStaffRepository branchStaffRepository;
    private final DentalServiceRepository dentalServiceRepository;
    private final BranchServiceRepository branchServiceRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final OrganizationUserRepository organizationUserRepository;
    private final PermissionRepository permissionRepository;
    private final PasswordEncoder passwordEncoder;
    private final OrganizationBootstrapHelper bootstrapHelper;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public List<BranchDtos.BranchResponse> listBranches() {
        AuthenticatedUser user = tenantAccessService.requireClinicMember();
        UUID orgId = user.getOrganizationId();
        return branchRepository.findAllByOrganization_IdAndDeletedAtIsNullOrderByCreatedAtAsc(orgId).stream()
                .filter(b -> user.isDoctor() || user.hasBranchAccess(b.getId()))
                .map(this::toBranchResponse)
                .toList();
    }

    @Transactional
    public BranchDtos.BranchResponse createBranch(BranchDtos.UpsertBranchRequest req) {
        tenantAccessService.requireDoctorOwner();
        Organization org = tenantAccessService.requireCurrentOrganization();
        Subscription sub = tenantAccessService.requireActiveSubscription(org.getId());

        int maxBranches = sub.getPlan().getMaxBranches();
        long activeCount = branchRepository.countByOrganization_IdAndDeletedAtIsNullAndActiveTrue(org.getId());
        if (maxBranches > 0 && activeCount >= maxBranches) {
            throw new SubscriptionRequiredException(
                    "Your '" + sub.getPlan().getName() + "' plan supports up to " + maxBranches
                            + " active branch(es). Please upgrade your subscription to add more branches.");
        }

        String code = req.getBranchCode() != null && !req.getBranchCode().isBlank()
                ? req.getBranchCode().trim().toUpperCase()
                : "BR-" + String.format("%02d", activeCount + 1);
        if (branchRepository.existsByOrganization_IdAndBranchCodeIgnoreCaseAndDeletedAtIsNull(org.getId(), code)) {
            throw new ConflictException("Branch code '" + code + "' already exists in your organization");
        }

        Branch branch = new Branch();
        branch.setOrganization(org);
        branch.setBranchCode(code);
        applyBranchFields(branch, req);
        branch = branchRepository.save(branch);

        bootstrapHelper.attachExistingServicesToNewBranch(org.getId(), branch);
        auditLogService.log(org.getId(), branch.getId(), "BRANCH_CREATED", "BRANCH",
                branch.getId().toString(), "Created branch: " + branch.getName());
        return toBranchResponse(branch);
    }

    @Transactional
    public BranchDtos.BranchResponse updateBranch(UUID branchId, BranchDtos.UpsertBranchRequest req) {
        tenantAccessService.requireDoctorOwner();
        Organization org = tenantAccessService.requireCurrentOrganization();
        tenantAccessService.requireActiveSubscription(org.getId());

        Branch branch = branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(branchId, org.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        applyBranchFields(branch, req);
        branch = branchRepository.save(branch);

        auditLogService.log(org.getId(), branch.getId(), "BRANCH_UPDATED", "BRANCH",
                branch.getId().toString(), "Updated branch: " + branch.getName());
        return toBranchResponse(branch);
    }

    @Transactional
    public void deleteBranch(UUID branchId) {
        tenantAccessService.requireDoctorOwner();
        Organization org = tenantAccessService.requireCurrentOrganization();
        tenantAccessService.requireActiveSubscription(org.getId());

        Branch branch = branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(branchId, org.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));

        long totalBranches = branchRepository.countByOrganization_IdAndDeletedAtIsNull(org.getId());
        if (totalBranches <= 1) {
            throw new ConflictException("Cannot delete your only clinic branch");
        }
        branch.setActive(false);
        branch.setDeletedAt(Instant.now());
        branchRepository.save(branch);
        auditLogService.log(org.getId(), branch.getId(), "BRANCH_DELETED", "BRANCH",
                branch.getId().toString(), "Deactivated & removed branch: " + branch.getName());
    }

    @Transactional(readOnly = true)
    public List<Permission> listPermissions() {
        tenantAccessService.requireClinicMember();
        return permissionRepository.findAllByOrderByCategoryAscNameAsc();
    }

    @Transactional(readOnly = true)
    public List<BranchDtos.BranchStaffResponse> listStaff(UUID branchId) {
        tenantAccessService.requireDoctorOwner();
        UUID orgId = tenantAccessService.requireOrganizationId();
        List<BranchStaff> list = branchId != null
                ? branchStaffRepository.findAllByOrganization_IdAndBranch_IdOrderByCreatedAtDesc(orgId, branchId)
                : branchStaffRepository.findAllByOrganization_IdOrderByCreatedAtDesc(orgId);
        return list.stream().map(this::toStaffResponse).toList();
    }

    @Transactional
    public BranchDtos.BranchStaffResponse createStaff(BranchDtos.CreateStaffRequest req) {
        tenantAccessService.requireDoctorOwner();
        Organization org = tenantAccessService.requireCurrentOrganization();
        Subscription sub = tenantAccessService.requireActiveSubscription(org.getId());

        if (!sub.getPlan().isStaffPermissionsEnabled() && req.getPermissions() != null && !req.getPermissions().isEmpty()) {
            // Still allow creating staff on plans up to maxStaffPerBranch, or require feature if configured
            // Enforce maxStaffPerBranch cleanly:
        }
        Branch branch = branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(req.getBranchId(), org.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));

        int maxStaff = sub.getPlan().getMaxStaffPerBranch();
        long currentStaff = branchStaffRepository.countByOrganization_IdAndBranch_IdAndActiveTrue(org.getId(), branch.getId());
        if (maxStaff > 0 && currentStaff >= maxStaff) {
            throw new SubscriptionRequiredException(
                    "Your '" + sub.getPlan().getName() + "' plan supports up to " + maxStaff
                            + " staff per branch. Upgrade to add more staff.");
        }

        String email = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(email)) {
            throw new ConflictException("A user with this email already exists");
        }

        Role staffRole = roleRepository.findByCode("BRANCH_STAFF")
                .orElseThrow(() -> new IllegalStateException("BRANCH_STAFF role missing"));

        User user = new User();
        user.setEmail(email);
        user.setPhone(req.getPhone());
        user.setFullName(req.getFullName().trim());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setRole(staffRole);
        user.setStatus("ACTIVE");
        user = userRepository.save(user);

        OrganizationUser ou = new OrganizationUser();
        ou.setOrganization(org);
        ou.setUser(user);
        ou.setRole(staffRole);
        ou.setOwner(false);
        ou.setActive(true);
        organizationUserRepository.save(ou);

        BranchStaff staff = new BranchStaff();
        staff.setOrganization(org);
        staff.setBranch(branch);
        staff.setUser(user);
        staff.setDesignation(req.getDesignation() == null ? "Front Desk" : req.getDesignation());
        staff.setPermissionsJson(serializePermissions(req.getPermissions()));
        staff.setActive(true);
        staff = branchStaffRepository.save(staff);

        auditLogService.log(org.getId(), branch.getId(), "STAFF_CREATED", "BRANCH_STAFF",
                staff.getId().toString(), "Added staff " + user.getEmail() + " to " + branch.getName());
        return toStaffResponse(staff);
    }

    @Transactional
    public BranchDtos.BranchStaffResponse updateStaff(UUID staffId, BranchDtos.UpdateStaffPermissionsRequest req) {
        tenantAccessService.requireDoctorOwner();
        UUID orgId = tenantAccessService.requireOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        BranchStaff staff = branchStaffRepository.findByIdAndOrganization_Id(staffId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found"));

        if (req.getDesignation() != null) {
            staff.setDesignation(req.getDesignation());
        }
        if (req.getPermissions() != null) {
            staff.setPermissionsJson(serializePermissions(req.getPermissions()));
        }
        if (req.getActive() != null) {
            staff.setActive(req.getActive());
        }
        staff = branchStaffRepository.save(staff);

        auditLogService.log(orgId, staff.getBranch().getId(), "STAFF_UPDATED", "BRANCH_STAFF",
                staff.getId().toString(), "Updated staff permissions for " + staff.getUser().getEmail());
        return toStaffResponse(staff);
    }

    @Transactional
    public void deleteStaff(UUID staffId) {
        tenantAccessService.requireDoctorOwner();
        UUID orgId = tenantAccessService.requireOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        BranchStaff staff = branchStaffRepository.findByIdAndOrganization_Id(staffId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found"));

        User staffUser = staff.getUser();
        branchStaffRepository.delete(staff);
        staffUser.setStatus("SUSPENDED");
        staffUser.setDeletedAt(Instant.now());
        userRepository.save(staffUser);

        auditLogService.log(orgId, staff.getBranch().getId(), "STAFF_REMOVED", "BRANCH_STAFF",
                staffId.toString(), "Removed staff " + staffUser.getEmail());
    }

    @Transactional(readOnly = true)
    public List<BranchDtos.DentalServiceResponse> listOrganizationServices() {
        UUID orgId = tenantAccessService.requireOrganizationId();
        return dentalServiceRepository.findAllByOrganizationIdAndDeletedAtIsNullOrderByCategoryAscNameAsc(orgId).stream()
                .map(s -> BranchDtos.DentalServiceResponse.builder()
                        .id(s.getId())
                        .name(s.getName())
                        .category(s.getCategory())
                        .description(s.getDescription())
                        .defaultPrice(s.getDefaultPrice())
                        .durationMinutes(s.getDurationMinutes())
                        .active(s.isActive())
                        .build())
                .toList();
    }

    @Transactional
    public BranchDtos.DentalServiceResponse createOrganizationService(BranchDtos.UpsertDentalServiceRequest req) {
        tenantAccessService.requireDoctorOwner();
        UUID orgId = tenantAccessService.requireOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        if (dentalServiceRepository.existsByOrganizationIdAndNameIgnoreCaseAndDeletedAtIsNull(orgId, req.getName().trim())) {
            throw new ConflictException("Service '" + req.getName() + "' already exists");
        }
        DentalService ds = new DentalService();
        ds.setOrganizationId(orgId);
        ds.setName(req.getName().trim());
        ds.setCategory(req.getCategory().trim());
        ds.setDescription(req.getDescription());
        ds.setDefaultPrice(req.getDefaultPrice());
        ds.setDurationMinutes(req.getDurationMinutes());
        ds.setActive(req.isActive());
        ds = dentalServiceRepository.save(ds);

        // Make available on all active branches by default
        for (Branch branch : branchRepository.findAllByOrganization_IdAndDeletedAtIsNullOrderByCreatedAtAsc(orgId)) {
            BranchService bs = new BranchService();
            bs.setOrganizationId(orgId);
            bs.setBranch(branch);
            bs.setDentalService(ds);
            bs.setPrice(ds.getDefaultPrice());
            bs.setDurationMinutes(ds.getDurationMinutes());
            bs.setAvailable(true);
            branchServiceRepository.save(bs);
        }

        return BranchDtos.DentalServiceResponse.builder()
                .id(ds.getId())
                .name(ds.getName())
                .category(ds.getCategory())
                .description(ds.getDescription())
                .defaultPrice(ds.getDefaultPrice())
                .durationMinutes(ds.getDurationMinutes())
                .active(ds.isActive())
                .build();
    }

    @Transactional(readOnly = true)
    public List<BranchDtos.BranchServiceResponse> listBranchServices(UUID branchId) {
        UUID orgId = tenantAccessService.requireOrganizationId();
        tenantAccessService.requireBranchAccess(branchId);
        return branchServiceRepository.findAllByOrganizationIdAndBranch_IdOrderByDentalService_NameAsc(orgId, branchId)
                .stream()
                .map(bs -> BranchDtos.BranchServiceResponse.builder()
                        .id(bs.getId())
                        .branchId(bs.getBranch().getId())
                        .dentalServiceId(bs.getDentalService().getId())
                        .serviceName(bs.getDentalService().getName())
                        .category(bs.getDentalService().getCategory())
                        .price(bs.getPrice())
                        .durationMinutes(bs.getDurationMinutes())
                        .available(bs.isAvailable())
                        .build())
                .toList();
    }

    @Transactional
    public BranchDtos.BranchServiceResponse upsertBranchService(UUID branchId, BranchDtos.UpsertBranchServiceRequest req) {
        tenantAccessService.requireDoctorOwner();
        UUID orgId = tenantAccessService.requireOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        Branch branch = branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(branchId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        DentalService ds = dentalServiceRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(req.getDentalServiceId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Dental service not found"));

        BranchService bs = branchServiceRepository
                .findByOrganizationIdAndBranch_IdAndDentalService_Id(orgId, branchId, ds.getId())
                .orElseGet(() -> {
                    BranchService n = new BranchService();
                    n.setOrganizationId(orgId);
                    n.setBranch(branch);
                    n.setDentalService(ds);
                    return n;
                });

        bs.setPrice(req.getPrice());
        bs.setDurationMinutes(req.getDurationMinutes());
        bs.setAvailable(req.isAvailable());
        bs = branchServiceRepository.save(bs);

        return BranchDtos.BranchServiceResponse.builder()
                .id(bs.getId())
                .branchId(branch.getId())
                .dentalServiceId(ds.getId())
                .serviceName(ds.getName())
                .category(ds.getCategory())
                .price(bs.getPrice())
                .durationMinutes(bs.getDurationMinutes())
                .available(bs.isAvailable())
                .build();
    }

    private void applyBranchFields(Branch branch, BranchDtos.UpsertBranchRequest req) {
        branch.setName(req.getName().trim());
        branch.setAddress(req.getAddress().trim());
        branch.setCity(req.getCity());
        branch.setState(req.getState());
        branch.setPostalCode(req.getPostalCode());
        branch.setPhone(req.getPhone().trim());
        branch.setEmail(req.getEmail());
        if (req.getOpeningTime() != null) branch.setOpeningTime(req.getOpeningTime());
        if (req.getClosingTime() != null) branch.setClosingTime(req.getClosingTime());
        if (req.getWorkingDays() != null) branch.setWorkingDays(req.getWorkingDays());
        branch.setAvailableDoctors(req.getAvailableDoctors());
        branch.setActive(req.isActive());
    }

    public BranchDtos.BranchResponse toBranchResponse(Branch b) {
        return BranchDtos.BranchResponse.builder()
                .id(b.getId())
                .organizationId(b.getOrganization().getId())
                .name(b.getName())
                .branchCode(b.getBranchCode())
                .address(b.getAddress())
                .city(b.getCity())
                .state(b.getState())
                .postalCode(b.getPostalCode())
                .phone(b.getPhone())
                .email(b.getEmail())
                .openingTime(b.getOpeningTime())
                .closingTime(b.getClosingTime())
                .workingDays(b.getWorkingDays())
                .availableDoctors(b.getAvailableDoctors())
                .active(b.isActive())
                .createdAt(b.getCreatedAt())
                .build();
    }

    private BranchDtos.BranchStaffResponse toStaffResponse(BranchStaff s) {
        return BranchDtos.BranchStaffResponse.builder()
                .id(s.getId())
                .branchId(s.getBranch().getId())
                .branchName(s.getBranch().getName())
                .userId(s.getUser().getId())
                .fullName(s.getUser().getFullName())
                .email(s.getUser().getEmail())
                .phone(s.getUser().getPhone())
                .designation(s.getDesignation())
                .permissions(parsePermissions(s.getPermissionsJson()))
                .active(s.isActive())
                .createdAt(s.getCreatedAt())
                .build();
    }

    private String serializePermissions(List<String> perms) {
        try {
            return objectMapper.writeValueAsString(perms == null ? Collections.emptyList() : perms);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private List<String> parsePermissions(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return Collections.emptyList();
        }
    }
}

