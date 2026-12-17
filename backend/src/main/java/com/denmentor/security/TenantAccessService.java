package com.denmentor.security;

import com.denmentor.entity.Organization;
import com.denmentor.entity.Subscription;
import com.denmentor.entity.SubscriptionPlan;
import com.denmentor.exception.ForbiddenException;
import com.denmentor.exception.ResourceNotFoundException;
import com.denmentor.exception.SubscriptionRequiredException;
import com.denmentor.repository.OrganizationRepository;
import com.denmentor.repository.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

@Service
@RequiredArgsConstructor
public class TenantAccessService {

    private final OrganizationRepository organizationRepository;
    private final SubscriptionRepository subscriptionRepository;

    public AuthenticatedUser requireCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthenticatedUser user)) {
            throw new ForbiddenException("Authentication required");
        }
        return user;
    }

    public AuthenticatedUser requireSuperAdmin() {
        AuthenticatedUser user = requireCurrentUser();
        if (!user.isSuperAdmin()) {
            throw new ForbiddenException("Super Admin access required");
        }
        return user;
    }

    public AuthenticatedUser requireDoctorOwner() {
        AuthenticatedUser user = requireCurrentUser();
        if (!user.isDoctor() || user.getOrganizationId() == null) {
            throw new ForbiddenException("Doctor clinic owner access required");
        }
        return user;
    }

    public AuthenticatedUser requireClinicMember() {
        AuthenticatedUser user = requireCurrentUser();
        if ((!user.isDoctor() && !user.isBranchStaff()) || user.getOrganizationId() == null) {
            throw new ForbiddenException("Clinic member access required");
        }
        return user;
    }

    public AuthenticatedUser requirePatientUser() {
        AuthenticatedUser user = requireCurrentUser();
        if (!user.isPatient()) {
            throw new ForbiddenException("Patient account required");
        }
        return user;
    }

    public UUID requireOrganizationId() {
        return requireClinicMember().getOrganizationId();
    }

    public Organization requireCurrentOrganization() {
        UUID orgId = requireOrganizationId();
        return organizationRepository.findByIdAndDeletedAtIsNull(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
    }

    public void requireBranchPermission(UUID branchId, String permissionCode) {
        AuthenticatedUser user = requireClinicMember();
        if (user.isDoctor()) {
            return;
        }
        if (branchId == null) {
            boolean hasAny = user.getBranchPermissions().values().stream()
                    .anyMatch(perms -> perms.contains(permissionCode));
            if (!hasAny) {
                throw new ForbiddenException("Permission '" + permissionCode + "' required");
            }
            return;
        }
        if (!user.hasBranchPermission(branchId, permissionCode)) {
            throw new ForbiddenException("You do not have permission '" + permissionCode + "' for this branch");
        }
    }

    public void requireBranchAccess(UUID branchId) {
        AuthenticatedUser user = requireClinicMember();
        if (user.isDoctor()) {
            return;
        }
        if (branchId != null && !user.hasBranchAccess(branchId)) {
            throw new ForbiddenException("You are not assigned to this branch");
        }
    }

    public Set<UUID> getAccessibleBranchIdsOrEmptyForDoctor() {
        AuthenticatedUser user = requireClinicMember();
        return user.getBranchPermissions().keySet();
    }

    public Subscription requireActiveSubscription(UUID organizationId) {
        Optional<Subscription> activeSubOpt = subscriptionRepository
                .findFirstByOrganization_IdAndStatusOrderByExpiryDateDesc(organizationId, "ACTIVE");

        if (activeSubOpt.isEmpty()) {
            throw new SubscriptionRequiredException(
                    "No active subscription found. Please purchase or renew a Den Mentor plan to perform operational actions.");
        }

        Subscription activeSub = activeSubOpt.get();
        if (activeSub.getExpiryDate() != null && activeSub.getExpiryDate().isBefore(Instant.now())) {
            activeSub.setStatus("EXPIRED");
            subscriptionRepository.save(activeSub);
            throw new SubscriptionRequiredException(
                    "Your subscription has expired. Existing records remain safely preserved; please renew to continue operations.");
        }
        return activeSub;
    }

    public void requireActivePlanFeature(
            UUID organizationId,
            Predicate<SubscriptionPlan> predicate,
            String featureName
    ) {
        Subscription sub = requireActiveSubscription(organizationId);
        if (!predicate.test(sub.getPlan())) {
            throw new SubscriptionRequiredException(
                    featureName + " is not included in your current '" + sub.getPlan().getName()
                            + "' plan. Please upgrade your subscription.");
        }
    }
}

