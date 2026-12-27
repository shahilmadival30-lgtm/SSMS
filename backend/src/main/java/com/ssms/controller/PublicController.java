package com.ssms.controller;

import com.ssms.common.ApiResponse;
import com.ssms.entity.ContactInquiry;
import com.ssms.repository.ContactInquiryRepository;
import com.ssms.repository.InstitutionRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/public")
@Tag(name = "Public", description = "Public website and contact endpoints")
public class PublicController {
    private final ContactInquiryRepository inquiryRepository;
    private final InstitutionRepository institutionRepository;

    public PublicController(ContactInquiryRepository inquiryRepository,
                            InstitutionRepository institutionRepository) {
        this.inquiryRepository = inquiryRepository;
        this.institutionRepository = institutionRepository;
    }

    public record ContactRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            String institution,
            String phone,
            String subject,
            @NotBlank String message
    ) {}

    @PostMapping("/contact")
    public ResponseEntity<ApiResponse<Map<String, Object>>> submitContact(@Valid @RequestBody ContactRequest req) {
        ContactInquiry ci = new ContactInquiry();
        ci.setName(req.name().trim());
        ci.setEmail(req.email().trim().toLowerCase());
        ci.setInstitution(req.institution());
        ci.setPhone(req.phone());
        ci.setSubject(req.subject());
        ci.setMessage(req.message().trim());
        ci.setStatus("NEW");
        ContactInquiry saved = inquiryRepository.save(ci);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
                "Thank you for reaching out. Your inquiry has been recorded.",
                Map.of("id", saved.getId(), "status", saved.getStatus())
        ));
    }

    @GetMapping("/institutions")
    public ApiResponse<List<Map<String, Object>>> listPublicInstitutions() {
        List<Map<String, Object>> list = institutionRepository.findByDeletedFalseOrderByNameAsc().stream()
                .filter(i -> "ACTIVE".equalsIgnoreCase(i.getStatus()))
                .map(i -> Map.<String, Object>of(
                        "id", i.getId(),
                        "code", i.getCode(),
                        "name", i.getName(),
                        "city", i.getCity() == null ? "" : i.getCity()
                ))
                .toList();
        return ApiResponse.ok(list);
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, String>> health() {
        return ApiResponse.ok(Map.of("status", "UP", "service", "Smart Student Management System API"));
    }
}
