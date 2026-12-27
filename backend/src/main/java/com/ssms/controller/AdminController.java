package com.ssms.controller;

import com.ssms.common.ApiResponse;
import com.ssms.common.AppException;
import com.ssms.common.PageResponse;
import com.ssms.entity.*;
import com.ssms.repository.*;
import com.ssms.security.SecurityUtils;
import com.ssms.service.AuditService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Super Admin & Governance", description = "Institutions, users, roles, permissions, audit logs, and inquiries")
public class AdminController {
    private final InstitutionRepository institutionRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final AuditLogRepository auditLogRepository;
    private final ContactInquiryRepository inquiryRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AdminController(InstitutionRepository institutionRepository, UserRepository userRepository,
                           RoleRepository roleRepository, PermissionRepository permissionRepository,
                           AuditLogRepository auditLogRepository, ContactInquiryRepository inquiryRepository,
                           PasswordEncoder passwordEncoder, AuditService auditService) {
        this.institutionRepository = institutionRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.auditLogRepository = auditLogRepository;
        this.inquiryRepository = inquiryRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    public record InstitutionRequest(
            @NotBlank String code, @NotBlank String name, String shortName,
            String email, String phone, String website, String address,
            String city, String state, String country, String postalCode,
            Integer establishedYear, String accreditation, String status
    ) {}

    public record CreateUserRequest(
            @NotBlank String firstName, @NotBlank String lastName,
            @NotBlank String username, @NotBlank @Email String email,
            @NotBlank @Size(min = 8) String password, String phone,
            @NotBlank String role, Long institutionId
    ) {}

    public record UpdateUserStatusRequest(@NotBlank String status) {}
    public record UpdateRolePermissionsRequest(List<String> permissionCodes) {}

    // ---- INSTITUTIONS ----
    @GetMapping("/institutions")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL')")
    public ApiResponse<List<Map<String, Object>>> listInstitutions() {
        List<Institution> list = SecurityUtils.isSuperAdmin()
                ? institutionRepository.findByDeletedFalseOrderByNameAsc()
                : institutionRepository.findById(SecurityUtils.currentInstitutionId()).stream().toList();
        return ApiResponse.ok(list.stream().map(this::toInstMap).toList());
    }

    @PostMapping("/institutions")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createInstitution(@Valid @RequestBody InstitutionRequest req) {
        if (institutionRepository.existsByCode(req.code().trim().toUpperCase())) {
            throw AppException.conflict("Institution code already exists");
        }
        Institution inst = new Institution();
        applyInst(inst, req);
        Institution saved = institutionRepository.save(inst);
        auditService.log(saved.getId(), "CREATE", "INSTITUTION", String.valueOf(saved.getId()), "Created institution " + saved.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Institution created", toInstMap(saved)));
    }

    @PutMapping("/institutions/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> updateInstitution(@PathVariable Long id, @Valid @RequestBody InstitutionRequest req) {
        Institution inst = institutionRepository.findById(id).orElseThrow(() -> AppException.notFound("Institution not found"));
        applyInst(inst, req);
        institutionRepository.save(inst);
        auditService.log(inst.getId(), "UPDATE", "INSTITUTION", String.valueOf(inst.getId()), "Updated institution " + inst.getName());
        return ApiResponse.ok("Institution updated", toInstMap(inst));
    }

    // ---- USERS ----
    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL')")
    @Transactional(readOnly = true)
    public ApiResponse<PageResponse<Map<String, Object>>> listUsers(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Long instId = SecurityUtils.currentInstitutionId();
        String search = (q == null) ? "" : q.trim();
        String roleFilter = (role == null) ? "" : role.trim().toUpperCase();
        Page<User> result = userRepository.searchUsers(instId, roleFilter, search,
                PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt")));
        Page<Map<String, Object>> mapped = result.map(this::toUserMap);
        return ApiResponse.ok(PageResponse.from(mapped));
    }

    @PostMapping("/users")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createUser(@Valid @RequestBody CreateUserRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw AppException.conflict("Email already exists");
        }
        if (userRepository.existsByUsernameIgnoreCase(req.username())) {
            throw AppException.conflict("Username already exists");
        }
        String roleCode = req.role().trim().toUpperCase();
        if (!SecurityUtils.isSuperAdmin() && ("SUPER_ADMIN".equals(roleCode) || "ADMIN".equals(roleCode))) {
            throw AppException.forbidden("Only Super Admin can create administrator accounts");
        }
        Role role = roleRepository.findByName(roleCode)
                .orElseThrow(() -> AppException.badRequest("Invalid role: " + roleCode));
        Long instId = SecurityUtils.requireInstitutionId(req.institutionId());
        Institution inst = instId == null ? null : institutionRepository.findById(instId)
                .orElseThrow(() -> AppException.badRequest("Institution not found"));

        User u = new User();
        u.setInstitution(inst);
        u.setFirstName(req.firstName().trim());
        u.setLastName(req.lastName().trim());
        u.setUsername(req.username().trim().toLowerCase());
        u.setEmail(req.email().trim().toLowerCase());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.setPhone(req.phone());
        u.setStatus("ACTIVE");
        u.setRoles(new HashSet<>(Set.of(role)));
        User saved = userRepository.save(u);
        auditService.log(instId, "CREATE", "USER", String.valueOf(saved.getId()), "Created user " + saved.getUsername() + " (" + roleCode + ")");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("User created", toUserMap(saved)));
    }

    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> updateUserStatus(@PathVariable Long id, @Valid @RequestBody UpdateUserStatusRequest req) {
        User u = userRepository.findById(id).orElseThrow(() -> AppException.notFound("User not found"));
        if (!SecurityUtils.isSuperAdmin()) {
            SecurityUtils.requireInstitutionId(u.getInstitution() != null ? u.getInstitution().getId() : null);
        }
        String st = req.status().trim().toUpperCase();
        if (!Set.of("ACTIVE", "INACTIVE", "SUSPENDED").contains(st)) {
            throw AppException.badRequest("Invalid status");
        }
        u.setStatus(st);
        userRepository.save(u);
        auditService.log(u.getInstitution() != null ? u.getInstitution().getId() : null,
                "STATUS_CHANGE", "USER", String.valueOf(u.getId()), "Status set to " + st);
        return ApiResponse.ok("User status updated", toUserMap(u));
    }

    // ---- ROLES & PERMISSIONS ----
    @GetMapping("/roles")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    public ApiResponse<List<Map<String, Object>>> listRoles() {
        return ApiResponse.ok(roleRepository.findAll().stream().map(r -> Map.<String, Object>of(
                "id", r.getId(),
                "name", r.getName(),
                "displayName", r.getDisplayName(),
                "description", r.getDescription() == null ? "" : r.getDescription(),
                "permissions", r.getPermissions().stream().map(Permission::getCode).sorted().toList()
        )).toList());
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    public ApiResponse<List<Permission>> listPermissions() {
        return ApiResponse.ok(permissionRepository.findAll());
    }

    @PutMapping("/roles/{roleId}/permissions")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> updateRolePermissions(@PathVariable Long roleId,
                                                                  @RequestBody UpdateRolePermissionsRequest req) {
        Role role = roleRepository.findById(roleId).orElseThrow(() -> AppException.notFound("Role not found"));
        Set<Permission> perms = new HashSet<>();
        if (req.permissionCodes() != null) {
            for (String code : req.permissionCodes()) {
                permissionRepository.findByCode(code).ifPresent(perms::add);
            }
        }
        role.setPermissions(perms);
        roleRepository.save(role);
        auditService.log(null, "UPDATE_PERMISSIONS", "ROLE", role.getName(), "Updated " + perms.size() + " permissions");
        return ApiResponse.ok("Permissions updated", Map.of("role", role.getName(), "count", perms.size()));
    }

    // ---- AUDIT LOGS ----
    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL')")
    public ApiResponse<PageResponse<AuditLog>> auditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size
    ) {
        PageRequest pr = PageRequest.of(page, Math.min(size, 100));
        Page<AuditLog> res = SecurityUtils.isSuperAdmin()
                ? auditLogRepository.findAllByOrderByCreatedAtDesc(pr)
                : auditLogRepository.findByInstitutionIdOrderByCreatedAtDesc(SecurityUtils.currentInstitutionId(), pr);
        return ApiResponse.ok(PageResponse.from(res));
    }

    // ---- CONTACT INQUIRIES ----
    @GetMapping("/inquiries")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<List<ContactInquiry>> listInquiries() {
        return ApiResponse.ok(inquiryRepository.findAllByOrderByCreatedAtDesc());
    }

    private void applyInst(Institution inst, InstitutionRequest req) {
        inst.setCode(req.code().trim().toUpperCase());
        inst.setName(req.name().trim());
        inst.setShortName(req.shortName());
        inst.setEmail(req.email());
        inst.setPhone(req.phone());
        inst.setWebsite(req.website());
        inst.setAddress(req.address());
        inst.setCity(req.city());
        inst.setState(req.state());
        inst.setCountry(req.country() == null ? "India" : req.country());
        inst.setPostalCode(req.postalCode());
        inst.setEstablishedYear(req.establishedYear());
        inst.setAccreditation(req.accreditation());
        if (req.status() != null && !req.status().isBlank()) inst.setStatus(req.status().toUpperCase());
    }

    private Map<String, Object> toInstMap(Institution i) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", i.getId());
        m.put("code", i.getCode());
        m.put("name", i.getName());
        m.put("shortName", i.getShortName());
        m.put("email", i.getEmail());
        m.put("phone", i.getPhone());
        m.put("website", i.getWebsite());
        m.put("address", i.getAddress());
        m.put("city", i.getCity());
        m.put("state", i.getState());
        m.put("country", i.getCountry());
        m.put("postalCode", i.getPostalCode());
        m.put("establishedYear", i.getEstablishedYear());
        m.put("accreditation", i.getAccreditation());
        m.put("status", i.getStatus());
        m.put("createdAt", i.getCreatedAt());
        return m;
    }

    private Map<String, Object> toUserMap(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("email", u.getEmail());
        m.put("firstName", u.getFirstName());
        m.put("lastName", u.getLastName());
        m.put("fullName", u.getFullName());
        m.put("phone", u.getPhone());
        m.put("status", u.getStatus());
        m.put("roles", u.getRoles().stream().map(Role::getName).sorted().toList());
        m.put("institutionId", u.getInstitution() != null ? u.getInstitution().getId() : null);
        m.put("institutionName", u.getInstitution() != null ? u.getInstitution().getName() : "Platform");
        m.put("lastLoginAt", u.getLastLoginAt());
        m.put("createdAt", u.getCreatedAt());
        return m;
    }
}
