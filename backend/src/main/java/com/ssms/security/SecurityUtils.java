package com.ssms.security;

import com.ssms.common.AppException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {}

    public static CustomUserDetails currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails details)) {
            throw AppException.unauthorized("Authentication required");
        }
        return details;
    }

    public static Long currentUserId() {
        return currentUser().getId();
    }

    public static Long currentInstitutionId() {
        CustomUserDetails u = currentUser();
        if (u.hasRole("SUPER_ADMIN")) return null;
        return u.getInstitutionId();
    }

    public static Long requireInstitutionId(Long requestedInstId) {
        CustomUserDetails u = currentUser();
        if (u.hasRole("SUPER_ADMIN")) {
            return requestedInstId;
        }
        if (u.getInstitutionId() == null) {
            throw AppException.forbidden("No institution is associated with your account");
        }
        if (requestedInstId != null && !requestedInstId.equals(u.getInstitutionId())) {
            throw AppException.forbidden("Access denied to another institution's resources");
        }
        return u.getInstitutionId();
    }

    public static boolean isSuperAdmin() {
        return currentUser().hasRole("SUPER_ADMIN");
    }

    public static boolean isAdminOrAbove() {
        CustomUserDetails u = currentUser();
        return u.hasRole("SUPER_ADMIN") || u.hasRole("ADMIN");
    }

    public static boolean isLeadership() {
        CustomUserDetails u = currentUser();
        return u.hasRole("SUPER_ADMIN") || u.hasRole("ADMIN") || u.hasRole("PRINCIPAL") || u.hasRole("HOD");
    }

    public static boolean isStaff() {
        CustomUserDetails u = currentUser();
        return u.hasRole("SUPER_ADMIN") || u.hasRole("ADMIN") || u.hasRole("PRINCIPAL")
                || u.hasRole("HOD") || u.hasRole("TEACHER");
    }
}
