package com.ssms.controller;

import com.ssms.common.ApiResponse;
import com.ssms.common.AppException;
import com.ssms.entity.*;
import com.ssms.repository.*;
import com.ssms.security.CustomUserDetails;
import com.ssms.security.JwtService;
import com.ssms.security.SecurityUtils;
import com.ssms.service.AuditService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "JWT login, registration, refresh, password management, and profile")
public class AuthController {
    private final AuthenticationManager authManager;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final InstitutionRepository institutionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final ParentRepository parentRepository;
    private final AuditService auditService;

    public AuthController(AuthenticationManager authManager, JwtService jwtService, PasswordEncoder passwordEncoder,
                          UserRepository userRepository, RoleRepository roleRepository,
                          InstitutionRepository institutionRepository, RefreshTokenRepository refreshTokenRepository,
                          PasswordResetTokenRepository resetTokenRepository, StudentRepository studentRepository,
                          FacultyRepository facultyRepository, ParentRepository parentRepository,
                          AuditService auditService) {
        this.authManager = authManager;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.institutionRepository = institutionRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.parentRepository = parentRepository;
        this.auditService = auditService;
    }

    public record LoginRequest(@NotBlank String identifier, @NotBlank String password) {}
    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 100) String firstName,
            @NotBlank @Size(min = 1, max = 100) String lastName,
            @NotBlank @Size(min = 3, max = 60) String username,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            String phone,
            Long institutionId,
            String requestedRole
    ) {}
    public record RefreshRequest(@NotBlank String refreshToken) {}
    public record ChangePasswordRequest(@NotBlank String currentPassword, @NotBlank @Size(min = 8) String newPassword) {}
    public record ForgotPasswordRequest(@NotBlank @Email String email) {}
    public record ResetPasswordRequest(@NotBlank String token, @NotBlank @Size(min = 8) String newPassword) {}
    public record UpdateProfileRequest(@NotBlank String firstName, @NotBlank String lastName, String phone, String avatarUrl) {}

    @PostMapping("/login")
    @Transactional
    public ApiResponse<Map<String, Object>> login(@Valid @RequestBody LoginRequest req) {
        Authentication auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.identifier().trim(), req.password()));
        CustomUserDetails principal = (CustomUserDetails) auth.getPrincipal();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> AppException.notFound("User not found"));
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        String accessToken = jwtService.generateAccessToken(principal);
        String rawRefresh = jwtService.generateOpaqueToken();
        RefreshToken rt = new RefreshToken();
        rt.setUser(user);
        rt.setTokenHash(jwtService.hashToken(rawRefresh));
        rt.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()));
        refreshTokenRepository.save(rt);

        auditService.logWithActor(
                user.getInstitution() != null ? user.getInstitution().getId() : null,
                user.getId(), user.getUsername(), "LOGIN", "USER", String.valueOf(user.getId()),
                "User authenticated successfully");

        return ApiResponse.ok("Login successful", Map.of(
                "accessToken", accessToken,
                "refreshToken", rawRefresh,
                "tokenType", "Bearer",
                "expiresInMs", jwtService.getAccessExpirationMs(),
                "user", toUserProfile(user)
        ));
    }

    @PostMapping("/register")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> register(@Valid @RequestBody RegisterRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw AppException.conflict("An account with this email already exists");
        }
        if (userRepository.existsByUsernameIgnoreCase(req.username())) {
            throw AppException.conflict("This username is already taken");
        }
        // Public registration allows STUDENT (instant), TEACHER (pending approval), and HOD (pending approval).
        // ADMIN accounts can never be self-registered publicly.
        String requested = req.requestedRole() == null ? "STUDENT" : req.requestedRole().trim().toUpperCase();
        String roleCode = switch (requested) {
            case "STUDENT", "TEACHER", "HOD" -> requested;
            default -> throw AppException.badRequest("Public registration is available for Student, Teacher, and HOD accounts only.");
        };
        boolean needsApproval = "TEACHER".equals(roleCode) || "HOD".equals(roleCode);

        Role role = roleRepository.findByName(roleCode)
                .orElseThrow(() -> AppException.badRequest("Role configuration missing"));

        Institution inst = null;
        if (req.institutionId() != null) {
            inst = institutionRepository.findById(req.institutionId())
                    .filter(i -> !i.isDeleted() && "ACTIVE".equalsIgnoreCase(i.getStatus()))
                    .orElseThrow(() -> AppException.badRequest("Selected institution not found"));
        } else {
            inst = institutionRepository.findByDeletedFalseOrderByNameAsc().stream().findFirst().orElse(null);
        }

        User user = new User();
        user.setInstitution(inst);
        user.setFirstName(req.firstName().trim());
        user.setLastName(req.lastName().trim());
        user.setUsername(req.username().trim().toLowerCase());
        user.setEmail(req.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPhone(req.phone());
        user.setStatus(needsApproval ? "PENDING" : "ACTIVE");
        user.setRoles(new HashSet<>(Set.of(role)));
        User saved = userRepository.save(user);

        auditService.logWithActor(inst != null ? inst.getId() : null, saved.getId(), saved.getUsername(),
                "REGISTER", "USER", String.valueOf(saved.getId()),
                "Self-registered with role " + roleCode + (needsApproval ? " (pending approval)" : ""));

        if (needsApproval) {
            return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
                    roleCode + " account submitted. An Admin must approve it before you can sign in.",
                    Map.of(
                            "pendingApproval", true,
                            "user", toUserProfile(saved)
                    )
            ));
        }

        CustomUserDetails details = new CustomUserDetails(saved);
        String accessToken = jwtService.generateAccessToken(details);
        String rawRefresh = jwtService.generateOpaqueToken();
        RefreshToken rt = new RefreshToken();
        rt.setUser(saved);
        rt.setTokenHash(jwtService.hashToken(rawRefresh));
        rt.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()));
        refreshTokenRepository.save(rt);

        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Registration successful", Map.of(
                "pendingApproval", false,
                "accessToken", accessToken,
                "refreshToken", rawRefresh,
                "tokenType", "Bearer",
                "expiresInMs", jwtService.getAccessExpirationMs(),
                "user", toUserProfile(saved)
        )));
    }

    @PostMapping("/refresh")
    @Transactional
    public ApiResponse<Map<String, Object>> refresh(@Valid @RequestBody RefreshRequest req) {
        String hash = jwtService.hashToken(req.refreshToken());
        RefreshToken rt = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> AppException.unauthorized("Invalid refresh token"));
        if (rt.isRevoked() || rt.getExpiresAt().isBefore(Instant.now())) {
            throw AppException.unauthorized("Refresh token expired or revoked");
        }
        User user = rt.getUser();
        if (user.isDeleted() || !"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw AppException.forbidden("Account is no longer active");
        }
        // Rotate refresh token
        rt.setRevoked(true);
        refreshTokenRepository.save(rt);

        String newRawRefresh = jwtService.generateOpaqueToken();
        RefreshToken next = new RefreshToken();
        next.setUser(user);
        next.setTokenHash(jwtService.hashToken(newRawRefresh));
        next.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()));
        refreshTokenRepository.save(next);

        CustomUserDetails details = new CustomUserDetails(user);
        return ApiResponse.ok(Map.of(
                "accessToken", jwtService.generateAccessToken(details),
                "refreshToken", newRawRefresh,
                "tokenType", "Bearer",
                "expiresInMs", jwtService.getAccessExpirationMs()
        ));
    }

    @PostMapping("/logout")
    @Transactional
    public ApiResponse<Void> logout(@RequestBody(required = false) RefreshRequest req) {
        if (req != null && req.refreshToken() != null && !req.refreshToken().isBlank()) {
            refreshTokenRepository.findByTokenHash(jwtService.hashToken(req.refreshToken()))
                    .ifPresent(rt -> { rt.setRevoked(true); refreshTokenRepository.save(rt); });
        }
        return ApiResponse.message("Logged out successfully");
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> me() {
        User user = userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> AppException.notFound("User not found"));
        return ApiResponse.ok(toUserProfile(user));
    }

    @PutMapping("/profile")
    @Transactional
    public ApiResponse<Map<String, Object>> updateProfile(@Valid @RequestBody UpdateProfileRequest req) {
        User user = userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> AppException.notFound("User not found"));
        user.setFirstName(req.firstName().trim());
        user.setLastName(req.lastName().trim());
        user.setPhone(req.phone());
        if (req.avatarUrl() != null) user.setAvatarUrl(req.avatarUrl());
        userRepository.save(user);
        return ApiResponse.ok("Profile updated", toUserProfile(user));
    }

    @PostMapping("/change-password")
    @Transactional
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        User user = userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> AppException.notFound("User not found"));
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw AppException.badRequest("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setPasswordChangedAt(Instant.now());
        userRepository.save(user);
        auditService.log(user.getInstitution() != null ? user.getInstitution().getId() : null,
                "PASSWORD_CHANGE", "USER", String.valueOf(user.getId()), "User changed password");
        return ApiResponse.message("Password changed successfully");
    }

    @PostMapping("/forgot-password")
    @Transactional
    public ApiResponse<Map<String, String>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        Optional<User> opt = userRepository.findByEmailIgnoreCaseAndDeletedFalse(req.email().trim());
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("status", "If an account with that email exists, reset instructions have been generated.");
        if (opt.isPresent()) {
            String raw = jwtService.generateOpaqueToken().substring(0, 32);
            PasswordResetToken prt = new PasswordResetToken();
            prt.setUser(opt.get());
            prt.setTokenHash(jwtService.hashToken(raw));
            prt.setExpiresAt(Instant.now().plusSeconds(3600));
            resetTokenRepository.save(prt);
            // Note: In production, deliver via SMTP instead of logging/returning token
            auditService.logWithActor(opt.get().getInstitution() != null ? opt.get().getInstitution().getId() : null,
                    opt.get().getId(), opt.get().getUsername(), "PASSWORD_RESET_REQUESTED", "USER",
                    String.valueOf(opt.get().getId()), "Reset token generated (configure SMTP for email delivery)");
        }
        return ApiResponse.ok(payload.get("status"), payload);
    }

    @PostMapping("/reset-password")
    @Transactional
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        PasswordResetToken prt = resetTokenRepository.findByTokenHash(jwtService.hashToken(req.token()))
                .orElseThrow(() -> AppException.badRequest("Invalid or expired reset token"));
        if (prt.isUsed() || prt.getExpiresAt().isBefore(Instant.now())) {
            throw AppException.badRequest("Invalid or expired reset token");
        }
        User user = prt.getUser();
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setPasswordChangedAt(Instant.now());
        userRepository.save(user);
        prt.setUsed(true);
        resetTokenRepository.save(prt);
        return ApiResponse.message("Password has been reset. You may now sign in.");
    }

    private Map<String, Object> toUserProfile(User user) {
        List<String> roles = user.getRoles().stream().map(Role::getName).sorted().toList();
        Set<String> perms = new TreeSet<>();
        user.getRoles().forEach(r -> r.getPermissions().forEach(p -> perms.add(p.getCode())));

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("username", user.getUsername());
        map.put("email", user.getEmail());
        map.put("firstName", user.getFirstName());
        map.put("lastName", user.getLastName());
        map.put("fullName", user.getFullName());
        map.put("phone", user.getPhone());
        map.put("avatarUrl", user.getAvatarUrl());
        map.put("status", user.getStatus());
        map.put("roles", roles);
        map.put("primaryRole", roles.isEmpty() ? "STUDENT" : roles.get(0));
        map.put("permissions", perms);
        if (user.getInstitution() != null) {
            map.put("institutionId", user.getInstitution().getId());
            map.put("institutionName", user.getInstitution().getName());
            map.put("institutionCode", user.getInstitution().getCode());
        }
        studentRepository.findByUserIdAndDeletedFalse(user.getId())
                .ifPresent(s -> { map.put("studentId", s.getId()); map.put("studentCode", s.getStudentCode()); });
        facultyRepository.findByUserIdAndDeletedFalse(user.getId())
                .ifPresent(f -> { map.put("facultyId", f.getId()); map.put("facultyCode", f.getFacultyCode()); map.put("departmentId", f.getDepartment().getId()); });
        parentRepository.findByUserId(user.getId())
                .ifPresent(p -> map.put("parentId", p.getId()));
        map.put("lastLoginAt", user.getLastLoginAt());
        return map;
    }
}
