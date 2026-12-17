package com.denmentor.service;

import com.denmentor.config.AppProperties;
import com.denmentor.dto.auth.AuthDtos;
import com.denmentor.entity.Branch;
import com.denmentor.entity.Organization;
import com.denmentor.entity.OrganizationUser;
import com.denmentor.entity.RefreshToken;
import com.denmentor.entity.Role;
import com.denmentor.entity.Subscription;
import com.denmentor.entity.User;
import com.denmentor.exception.ApiException;
import com.denmentor.exception.ConflictException;
import com.denmentor.exception.ForbiddenException;
import com.denmentor.exception.ResourceNotFoundException;
import com.denmentor.repository.BranchRepository;
import com.denmentor.repository.OrganizationRepository;
import com.denmentor.repository.OrganizationUserRepository;
import com.denmentor.repository.RefreshTokenRepository;
import com.denmentor.repository.RoleRepository;
import com.denmentor.repository.SubscriptionRepository;
import com.denmentor.repository.UserRepository;
import com.denmentor.security.AuthenticatedUser;
import com.denmentor.security.JwtAuthenticationFilter;
import com.denmentor.security.JwtService;
import com.denmentor.security.TenantAccessService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationUserRepository organizationUserRepository;
    private final BranchRepository branchRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final TenantAccessService tenantAccessService;
    private final AuditLogService auditLogService;
    private final OrganizationBootstrapHelper organizationBootstrapHelper;
    private final PatientPortalService patientPortalService;
    private final AppProperties appProperties;

    @Transactional
    public AuthDtos.AuthResponse registerDoctor(AuthDtos.DoctorRegisterRequest req) {
        String normalizedEmail = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        Role doctorRole = roleRepository.findByCode("DOCTOR")
                .orElseThrow(() -> new IllegalStateException("DOCTOR role missing"));

        User doctor = new User();
        doctor.setEmail(normalizedEmail);
        doctor.setPhone(req.getPhone().trim());
        doctor.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        doctor.setFullName(req.getFullName().trim());
        doctor.setRole(doctorRole);
        doctor.setStatus("ACTIVE");
        doctor.setSpecialization(req.getSpecialization());
        doctor.setRegistrationNumber(req.getRegistrationNumber());
        doctor.setLastLoginAt(Instant.now());
        doctor = userRepository.save(doctor);

        Organization org = new Organization();
        org.setOwnerUser(doctor);
        org.setName(req.getOrganizationName().trim());
        org.setSlug(generateUniqueSlug(req.getOrganizationName()));
        org.setClinicCode(generateUniqueClinicCode());
        org.setEmail(normalizedEmail);
        org.setPhone(req.getPhone().trim());
        org.setAddress(req.getMainBranchAddress().trim());
        org.setStatus("ACTIVE");
        org = organizationRepository.save(org);

        OrganizationUser orgUser = new OrganizationUser();
        orgUser.setOrganization(org);
        orgUser.setUser(doctor);
        orgUser.setRole(doctorRole);
        orgUser.setOwner(true);
        orgUser.setActive(true);
        organizationUserRepository.save(orgUser);

        Branch mainBranch = new Branch();
        mainBranch.setOrganization(org);
        mainBranch.setName(req.getMainBranchName().trim());
        mainBranch.setBranchCode("MAIN-01");
        mainBranch.setAddress(req.getMainBranchAddress().trim());
        mainBranch.setCity(req.getCity());
        mainBranch.setState(req.getState());
        mainBranch.setPhone(req.getPhone().trim());
        mainBranch.setEmail(normalizedEmail);
        mainBranch.setAvailableDoctors(doctor.getFullName());
        mainBranch.setActive(true);
        mainBranch = branchRepository.save(mainBranch);
        organizationBootstrapHelper.seedDefaultsForOrganizationAndBranch(org.getId(), mainBranch);

        auditLogService.log(org.getId(), mainBranch.getId(), "DOCTOR_REGISTERED", "ORGANIZATION",
                org.getId().toString(), "Registered clinic organization: " + org.getName());

        AuthenticatedUser authUser = jwtAuthenticationFilter.loadAuthenticatedUser(doctor.getId());
        return issueTokenPair(doctor, authUser);
    }

    @Transactional
    public AuthDtos.AuthResponse registerPatient(AuthDtos.PatientRegisterRequest req) {
        String normalizedEmail = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        Role patientRole = roleRepository.findByCode("PATIENT")
                .orElseThrow(() -> new IllegalStateException("PATIENT role missing"));

        User patientUser = new User();
        patientUser.setEmail(normalizedEmail);
        patientUser.setPhone(req.getPhone().trim());
        patientUser.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        patientUser.setFullName(req.getFullName().trim());
        patientUser.setRole(patientRole);
        patientUser.setStatus("ACTIVE");
        patientUser.setLastLoginAt(Instant.now());
        patientUser = userRepository.save(patientUser);

        if (req.getClinicCode() != null && !req.getClinicCode().isBlank()) {
            patientPortalService.linkPatientUserToClinic(patientUser, req.getClinicCode(), null);
        }

        auditLogService.log(null, null, "PATIENT_REGISTERED", "USER",
                patientUser.getId().toString(), "Patient mobile account registered");

        AuthenticatedUser authUser = jwtAuthenticationFilter.loadAuthenticatedUser(patientUser.getId());
        return issueTokenPair(patientUser, authUser);
    }

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest req) {
        String email = req.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        if ("SUSPENDED".equalsIgnoreCase(user.getStatus())) {
            throw new ForbiddenException("Your account has been suspended. Please contact Den Mentor support.");
        }

        AuthenticatedUser authUser = jwtAuthenticationFilter.loadAuthenticatedUser(user.getId());
        if (authUser == null) {
            throw new ForbiddenException("Organization access suspended or unavailable");
        }

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        auditLogService.log(authUser.getOrganizationId(), null, "USER_LOGIN", "USER",
                user.getId().toString(), "Successful login for role " + authUser.getRoleCode());

        return issueTokenPair(user, authUser);
    }

    @Transactional
    public AuthDtos.AuthResponse refresh(AuthDtos.RefreshTokenRequest req) {
        String hashed = jwtService.hashToken(req.getRefreshToken());
        RefreshToken existing = refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(hashed)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            existing.setRevokedAt(Instant.now());
            refreshTokenRepository.save(existing);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token expired");
        }

        existing.setRevokedAt(Instant.now());
        refreshTokenRepository.save(existing);

        User user = existing.getUser();
        if ("SUSPENDED".equalsIgnoreCase(user.getStatus())) {
            throw new ForbiddenException("Account is suspended");
        }
        AuthenticatedUser authUser = jwtAuthenticationFilter.loadAuthenticatedUser(user.getId());
        if (authUser == null) {
            throw new ForbiddenException("Organization access unavailable");
        }

        return issueTokenPair(user, authUser);
    }

    @Transactional
    public void logout(AuthDtos.RefreshTokenRequest req) {
        if (req != null && req.getRefreshToken() != null && !req.getRefreshToken().isBlank()) {
            String hashed = jwtService.hashToken(req.getRefreshToken());
            refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(hashed).ifPresent(rt -> {
                rt.setRevokedAt(Instant.now());
                refreshTokenRepository.save(rt);
            });
        }
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserProfileResponse getCurrentProfile() {
        AuthenticatedUser authUser = tenantAccessService.requireCurrentUser();
        User user = userRepository.findByIdAndDeletedAtIsNull(authUser.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return buildUserProfile(user, authUser);
    }

    private AuthDtos.AuthResponse issueTokenPair(User user, AuthenticatedUser authUser) {
        String accessToken = jwtService.generateAccessToken(
                user.getId(),
                user.getEmail(),
                authUser.getRoleCode(),
                authUser.getOrganizationId()
        );

        String rawRefresh = UUID.randomUUID() + "." + UUID.randomUUID();
        RefreshToken rt = new RefreshToken();
        rt.setUser(user);
        rt.setTokenHash(jwtService.hashToken(rawRefresh));
        rt.setExpiresAt(Instant.now().plusMillis(appProperties.getJwt().getRefreshExpirationMs()));
        refreshTokenRepository.save(rt);

        return AuthDtos.AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(rawRefresh)
                .user(buildUserProfile(user, authUser))
                .build();
    }

    private AuthDtos.UserProfileResponse buildUserProfile(User user, AuthenticatedUser authUser) {
        String orgName = null;
        String clinicCode = null;
        String subStatus = null;
        String activePlanCode = null;
        String activePlanName = null;
        List<AuthDtos.BranchSummary> accessibleBranches = Collections.emptyList();

        if (authUser.getOrganizationId() != null) {
            Optional<Organization> orgOpt = organizationRepository.findByIdAndDeletedAtIsNull(authUser.getOrganizationId());
            if (orgOpt.isPresent()) {
                Organization org = orgOpt.get();
                orgName = org.getName();
                clinicCode = org.getClinicCode();

                List<Branch> orgBranches = branchRepository.findAllByOrganization_IdAndDeletedAtIsNullOrderByCreatedAtAsc(org.getId());
                accessibleBranches = orgBranches.stream()
                        .filter(b -> authUser.isDoctor() || authUser.hasBranchAccess(b.getId()))
                        .map(b -> AuthDtos.BranchSummary.builder()
                                .id(b.getId())
                                .name(b.getName())
                                .branchCode(b.getBranchCode())
                                .city(b.getCity())
                                .active(b.isActive())
                                .build())
                        .toList();

                Optional<Subscription> latestSub = subscriptionRepository.findFirstByOrganization_IdOrderByCreatedAtDesc(org.getId());
                if (latestSub.isPresent()) {
                    Subscription sub = latestSub.get();
                    if ("ACTIVE".equals(sub.getStatus()) && sub.getExpiryDate() != null && sub.getExpiryDate().isBefore(Instant.now())) {
                        subStatus = "EXPIRED";
                    } else {
                        subStatus = sub.getStatus();
                    }
                    activePlanCode = sub.getPlan().getCode();
                    activePlanName = sub.getPlan().getName();
                } else {
                    subStatus = "NONE";
                }
            }
        }

        return AuthDtos.UserProfileResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .phone(user.getPhone())
                .fullName(user.getFullName())
                .role(authUser.getRoleCode())
                .status(user.getStatus())
                .specialization(user.getSpecialization())
                .registrationNumber(user.getRegistrationNumber())
                .organizationId(authUser.getOrganizationId())
                .organizationName(orgName)
                .clinicCode(clinicCode)
                .subscriptionStatus(subStatus)
                .activePlanCode(activePlanCode)
                .activePlanName(activePlanName)
                .branchPermissions(authUser.getBranchPermissions())
                .accessibleBranches(accessibleBranches)
                .build();
    }

    private String generateUniqueSlug(String name) {
        String base = name.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (base.isBlank()) {
            base = "clinic";
        }
        String candidate = base;
        int attempt = 1;
        while (organizationRepository.existsBySlugIgnoreCase(candidate)) {
            candidate = base + "-" + (++attempt);
        }
        return candidate;
    }

    private String generateUniqueClinicCode() {
        for (int i = 0; i < 20; i++) {
            StringBuilder sb = new StringBuilder("DM-");
            for (int j = 0; j < 6; j++) {
                sb.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
            }
            String code = sb.toString();
            if (!organizationRepository.existsByClinicCodeIgnoreCase(code)) {
                return code;
            }
        }
        return "DM-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
