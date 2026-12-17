package com.denmentor.security;

import com.denmentor.entity.BranchStaff;
import com.denmentor.entity.OrganizationUser;
import com.denmentor.entity.User;
import com.denmentor.repository.BranchStaffRepository;
import com.denmentor.repository.OrganizationUserRepository;
import com.denmentor.repository.UserRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final OrganizationUserRepository organizationUserRepository;
    private final BranchStaffRepository branchStaffRepository;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        String token = null;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        } else if (request.getParameter("token") != null && isStreamEndpoint(request)) {
            token = request.getParameter("token");
        }

        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            if (jwtService.isTokenValid(token)) {
                UUID userId = jwtService.extractUserId(token);
                AuthenticatedUser authUser = loadAuthenticatedUser(userId);
                if (authUser != null && authUser.isEnabled() && authUser.isAccountNonLocked()) {
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(authUser, null, authUser.getAuthorities());
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean isStreamEndpoint(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.contains("/download") || uri.contains("/preview") || uri.contains("/pdf");
    }

    public AuthenticatedUser loadAuthenticatedUser(UUID userId) {
        User user = userRepository.findByIdAndDeletedAtIsNull(userId).orElse(null);
        if (user == null) {
            return null;
        }
        String roleCode = user.getRole().getCode();
        UUID organizationId = null;
        Map<UUID, Set<String>> branchPermissions = new HashMap<>();

        if ("DOCTOR".equals(roleCode) || "BRANCH_STAFF".equals(roleCode)) {
            List<OrganizationUser> orgUsers = organizationUserRepository.findByUser_IdAndActiveTrue(user.getId());
            if (!orgUsers.isEmpty()) {
                OrganizationUser ou = orgUsers.get(0);
                if ("SUSPENDED".equalsIgnoreCase(ou.getOrganization().getStatus())) {
                    return null;
                }
                organizationId = ou.getOrganization().getId();
            }
        }

        if ("BRANCH_STAFF".equals(roleCode)) {
            List<BranchStaff> assignments = branchStaffRepository.findAllByUser_IdAndActiveTrue(user.getId());
            for (BranchStaff staff : assignments) {
                branchPermissions.put(staff.getBranch().getId(), parsePermissions(staff.getPermissionsJson()));
            }
        }

        return new AuthenticatedUser(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPasswordHash(),
                roleCode,
                user.getStatus(),
                organizationId,
                branchPermissions
        );
    }

    private Set<String> parsePermissions(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptySet();
        }
        try {
            List<String> list = objectMapper.readValue(json, new TypeReference<>() {});
            return new HashSet<>(list);
        } catch (Exception ex) {
            return Collections.emptySet();
        }
    }
}

