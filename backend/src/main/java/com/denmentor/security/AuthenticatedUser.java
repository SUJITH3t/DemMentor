package com.denmentor.security;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Getter
public class AuthenticatedUser implements UserDetails {

    private final UUID userId;
    private final String email;
    private final String fullName;
    private final String passwordHash;
    private final String roleCode;
    private final String status;
    private final UUID organizationId;
    private final Map<UUID, Set<String>> branchPermissions;

    public AuthenticatedUser(
            UUID userId,
            String email,
            String fullName,
            String passwordHash,
            String roleCode,
            String status,
            UUID organizationId,
            Map<UUID, Set<String>> branchPermissions
    ) {
        this.userId = userId;
        this.email = email;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.roleCode = roleCode;
        this.status = status;
        this.organizationId = organizationId;
        this.branchPermissions = branchPermissions == null ? Collections.emptyMap() : branchPermissions;
    }

    public boolean isSuperAdmin() {
        return "SUPER_ADMIN".equals(roleCode);
    }

    public boolean isDoctor() {
        return "DOCTOR".equals(roleCode);
    }

    public boolean isBranchStaff() {
        return "BRANCH_STAFF".equals(roleCode);
    }

    public boolean isPatient() {
        return "PATIENT".equals(roleCode);
    }

    public boolean hasBranchAccess(UUID branchId) {
        if (isDoctor()) {
            return true;
        }
        return isBranchStaff() && branchPermissions.containsKey(branchId);
    }

    public boolean hasBranchPermission(UUID branchId, String permissionCode) {
        if (isDoctor()) {
            return true;
        }
        if (!isBranchStaff() || branchId == null) {
            return false;
        }
        Set<String> perms = branchPermissions.get(branchId);
        return perms != null && perms.contains(permissionCode);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + roleCode));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return !"SUSPENDED".equalsIgnoreCase(status);
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return "ACTIVE".equalsIgnoreCase(status);
    }
}

