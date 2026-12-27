package com.ssms.controller;

import com.ssms.common.ApiResponse;
import com.ssms.common.AppException;
import com.ssms.entity.*;
import com.ssms.repository.*;
import com.ssms.security.CustomUserDetails;
import com.ssms.security.SecurityUtils;
import com.ssms.service.AuditService;
import com.ssms.service.NotificationService;
import com.ssms.service.ReportExportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/v1/fees")
@Tag(name = "Fees & Scholarships", description = "Fee structures, scholarships, student fee ledgers, verified payments, and PDF receipts")
public class FeeController {
    private final FeeStructureRepository feeStructureRepository;
    private final ScholarshipRepository scholarshipRepository;
    private final StudentFeeRepository studentFeeRepository;
    private final PaymentRepository paymentRepository;
    private final CourseRepository courseRepository;
    private final SemesterRepository semesterRepository;
    private final AcademicYearRepository academicYearRepository;
    private final StudentRepository studentRepository;
    private final StudentParentRepository studentParentRepository;
    private final InstitutionRepository institutionRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final ReportExportService exportService;

    public FeeController(FeeStructureRepository feeStructureRepository, ScholarshipRepository scholarshipRepository,
                         StudentFeeRepository studentFeeRepository, PaymentRepository paymentRepository,
                         CourseRepository courseRepository, SemesterRepository semesterRepository,
                         AcademicYearRepository academicYearRepository, StudentRepository studentRepository,
                         StudentParentRepository studentParentRepository, InstitutionRepository institutionRepository,
                         UserRepository userRepository, AuditService auditService,
                         NotificationService notificationService, ReportExportService exportService) {
        this.feeStructureRepository = feeStructureRepository;
        this.scholarshipRepository = scholarshipRepository;
        this.studentFeeRepository = studentFeeRepository;
        this.paymentRepository = paymentRepository;
        this.courseRepository = courseRepository;
        this.semesterRepository = semesterRepository;
        this.academicYearRepository = academicYearRepository;
        this.studentRepository = studentRepository;
        this.studentParentRepository = studentParentRepository;
        this.institutionRepository = institutionRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.exportService = exportService;
    }

    public record FeeStructureReq(@NotBlank String name, @NotNull Long courseId, Long semesterId,
                                  BigDecimal tuitionFee, BigDecimal examFee, BigDecimal labFee, BigDecimal otherFee, LocalDate dueDate) {}
    public record ScholarshipReq(@NotBlank String name, String code, @NotBlank String discountType, @NotNull BigDecimal discountValue, String eligibility) {}
    public record AssignFeeReq(@NotNull Long studentId, @NotNull Long feeStructureId, Long scholarshipId, BigDecimal concessionAmount, String remarks) {}
    public record RecordPaymentReq(@NotNull Long studentFeeId, @NotNull BigDecimal amount, @NotBlank String paymentMethod, String transactionRef, String remarks) {}

    @GetMapping("/structures")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> listStructures() {
        Long instId = SecurityUtils.currentInstitutionId();
        List<FeeStructure> list = instId != null ? feeStructureRepository.findByInstitutionIdOrderByCreatedAtDesc(instId)
                : feeStructureRepository.findAll();
        return ApiResponse.ok(list.stream().map(f -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.getId());
            m.put("name", f.getName());
            m.put("courseName", f.getCourse().getName());
            m.put("semesterName", f.getSemester() != null ? f.getSemester().getName() : "Annual");
            m.put("tuitionFee", f.getTuitionFee());
            m.put("examFee", f.getExamFee());
            m.put("labFee", f.getLabFee());
            m.put("otherFee", f.getOtherFee());
            m.put("totalFee", f.getTotalFee());
            m.put("dueDate", f.getDueDate() == null ? "" : f.getDueDate().toString());
            m.put("status", f.getStatus());
            return m;
        }).toList());
    }

    @PostMapping("/structures")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createStructure(@Valid @RequestBody FeeStructureReq req) {
        Course course = courseRepository.findById(req.courseId()).orElseThrow(() -> AppException.notFound("Course not found"));
        SecurityUtils.requireInstitutionId(course.getInstitution().getId());
        BigDecimal tuition = nz(req.tuitionFee());
        BigDecimal exam = nz(req.examFee());
        BigDecimal lab = nz(req.labFee());
        BigDecimal other = nz(req.otherFee());
        FeeStructure fs = new FeeStructure();
        fs.setInstitution(course.getInstitution());
        fs.setCourse(course);
        if (req.semesterId() != null) semesterRepository.findById(req.semesterId()).ifPresent(fs::setSemester);
        fs.setAcademicYear(academicYearRepository.findFirstByInstitutionIdAndCurrentTrue(course.getInstitution().getId()).orElse(null));
        fs.setName(req.name().trim());
        fs.setTuitionFee(tuition);
        fs.setExamFee(exam);
        fs.setLabFee(lab);
        fs.setOtherFee(other);
        fs.setTotalFee(tuition.add(exam).add(lab).add(other));
        fs.setDueDate(req.dueDate());
        FeeStructure saved = feeStructureRepository.save(fs);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Fee structure created", Map.of("id", saved.getId(), "totalFee", saved.getTotalFee())));
    }

    @GetMapping("/scholarships")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> listScholarships() {
        Long instId = SecurityUtils.currentInstitutionId();
        List<Scholarship> list = instId != null ? scholarshipRepository.findByInstitutionIdOrderByNameAsc(instId) : scholarshipRepository.findAll();
        return ApiResponse.ok(list.stream().map(this::toScholarshipMap).toList());
    }

    @PostMapping("/scholarships")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createScholarship(@Valid @RequestBody ScholarshipReq req) {
        Long instId = SecurityUtils.currentInstitutionId();
        Institution inst = instId != null ? institutionRepository.findById(instId).orElseThrow()
                : institutionRepository.findByDeletedFalseOrderByNameAsc().stream().findFirst().orElseThrow();
        Scholarship s = new Scholarship();
        s.setInstitution(inst);
        s.setName(req.name().trim());
        s.setCode(req.code());
        s.setDiscountType(req.discountType().trim().toUpperCase());
        s.setDiscountValue(req.discountValue());
        s.setEligibility(req.eligibility());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Scholarship created", toScholarshipMap(scholarshipRepository.save(s))));
    }

    private Map<String, Object> toScholarshipMap(Scholarship s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("name", s.getName());
        m.put("code", s.getCode());
        m.put("discountType", s.getDiscountType());
        m.put("discountValue", s.getDiscountValue());
        m.put("eligibility", s.getEligibility());
        m.put("status", s.getStatus());
        return m;
    }

    @PostMapping("/assign")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> assignFee(@Valid @RequestBody AssignFeeReq req) {
        Student student = studentRepository.findById(req.studentId()).orElseThrow(() -> AppException.notFound("Student not found"));
        FeeStructure fs = feeStructureRepository.findById(req.feeStructureId()).orElseThrow(() -> AppException.notFound("Fee structure not found"));
        if (studentFeeRepository.findByStudentIdAndFeeStructureId(student.getId(), fs.getId()).isPresent()) {
            throw AppException.conflict("This fee structure is already assigned to the student");
        }
        BigDecimal gross = fs.getTotalFee();
        BigDecimal concession = nz(req.concessionAmount());
        Scholarship sch = null;
        if (req.scholarshipId() != null) {
            sch = scholarshipRepository.findById(req.scholarshipId()).orElseThrow(() -> AppException.notFound("Scholarship not found"));
            if ("PERCENTAGE".equalsIgnoreCase(sch.getDiscountType())) {
                concession = concession.add(gross.multiply(sch.getDiscountValue()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
            } else {
                concession = concession.add(sch.getDiscountValue());
            }
        }
        if (concession.compareTo(gross) > 0) concession = gross;
        BigDecimal net = gross.subtract(concession);

        StudentFee sf = new StudentFee();
        sf.setInstitution(student.getInstitution());
        sf.setStudent(student);
        sf.setFeeStructure(fs);
        sf.setScholarship(sch);
        sf.setGrossAmount(gross);
        sf.setConcessionAmount(concession);
        sf.setNetAmount(net);
        sf.setPaidAmount(BigDecimal.ZERO);
        sf.setDueDate(fs.getDueDate());
        sf.setStatus(net.compareTo(BigDecimal.ZERO) == 0 ? "WAIVED" : "PENDING");
        sf.setRemarks(req.remarks());
        StudentFee saved = studentFeeRepository.save(sf);
        notificationService.notify(student.getUser(), "Fee Invoice Issued",
                "Fee '" + fs.getName() + "' (Net: " + net + ") has been assigned to your account.", "FEE", "/app/fees");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Fee assigned", toFeeMap(saved)));
    }

    @GetMapping("/ledger")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> ledger(@RequestParam(required = false) Long studentId) {
        CustomUserDetails u = SecurityUtils.currentUser();
        List<StudentFee> list;
        if (u.hasRole("STUDENT")) {
            Student s = studentRepository.findByUserIdAndDeletedFalse(u.getId()).orElseThrow(() -> AppException.notFound("Student not found"));
            list = studentFeeRepository.findByStudentIdOrderByDueDateAsc(s.getId());
        } else if (studentId != null) {
            if (u.hasRole("PARENT") && !studentParentRepository.existsByParentUserIdAndStudentId(u.getId(), studentId)) {
                throw AppException.forbidden("Access denied");
            }
            list = studentFeeRepository.findByStudentIdOrderByDueDateAsc(studentId);
        } else if (u.hasRole("PARENT")) {
            list = List.of();
        } else {
            Long instId = SecurityUtils.currentInstitutionId();
            list = instId != null ? studentFeeRepository.findByInstitutionIdOrderByCreatedAtDesc(instId)
                    : studentFeeRepository.findAll();
        }
        return ApiResponse.ok(list.stream().map(this::toFeeMap).toList());
    }

    @PostMapping("/payments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> recordPayment(@Valid @RequestBody RecordPaymentReq req) {
        StudentFee sf = studentFeeRepository.findById(req.studentFeeId()).orElseThrow(() -> AppException.notFound("Student fee record not found"));
        SecurityUtils.requireInstitutionId(sf.getInstitution().getId());
        if (req.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw AppException.badRequest("Payment amount must be greater than zero");
        }
        if (req.amount().compareTo(sf.getPendingAmount()) > 0) {
            throw AppException.badRequest("Payment exceeds pending balance of " + sf.getPendingAmount());
        }
        String method = req.paymentMethod().trim().toUpperCase();
        if ("ONLINE_GATEWAY".equals(method)) {
            throw AppException.badRequest("Online gateway payments require verified provider webhook integration (set PAYMENT_PROVIDER and API keys).");
        }
        String receipt = "RCPT-" + System.currentTimeMillis() + "-" + (int) (Math.random() * 900 + 100);
        Payment p = new Payment();
        p.setInstitution(sf.getInstitution());
        p.setStudentFee(sf);
        p.setStudent(sf.getStudent());
        p.setReceiptNumber(receipt);
        p.setAmount(req.amount());
        p.setPaymentMethod(method);
        p.setTransactionRef(req.transactionRef());
        p.setVerificationStatus("VERIFIED");
        p.setPaymentDate(Instant.now());
        p.setRemarks(req.remarks());
        userRepository.findById(SecurityUtils.currentUserId()).ifPresent(p::setRecordedBy);
        Payment saved = paymentRepository.save(p);

        sf.setPaidAmount(sf.getPaidAmount().add(req.amount()));
        sf.setStatus(sf.getPendingAmount().compareTo(BigDecimal.ZERO) == 0 ? "PAID" : "PARTIAL");
        studentFeeRepository.save(sf);

        auditService.log(sf.getInstitution().getId(), "PAYMENT", "STUDENT_FEE", String.valueOf(sf.getId()),
                "Recorded payment " + receipt + " amount " + req.amount() + " (" + method + ")");
        notificationService.notify(sf.getStudent().getUser(), "Payment Received",
                "Payment of " + req.amount() + " received. Receipt: " + receipt, "FEE", "/app/fees");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Payment recorded", toPaymentMap(saved)));
    }

    @GetMapping("/payments")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> listPayments(@RequestParam(required = false) Long studentId) {
        CustomUserDetails u = SecurityUtils.currentUser();
        List<Payment> list;
        if (u.hasRole("STUDENT")) {
            Student s = studentRepository.findByUserIdAndDeletedFalse(u.getId()).orElseThrow();
            list = paymentRepository.findByStudentIdOrderByPaymentDateDesc(s.getId());
        } else if (studentId != null) {
            if (u.hasRole("PARENT") && !studentParentRepository.existsByParentUserIdAndStudentId(u.getId(), studentId)) {
                throw AppException.forbidden("Access denied");
            }
            list = paymentRepository.findByStudentIdOrderByPaymentDateDesc(studentId);
        } else {
            Long instId = SecurityUtils.currentInstitutionId();
            list = instId != null ? paymentRepository.findByInstitutionIdOrderByPaymentDateDesc(instId) : paymentRepository.findAll();
        }
        return ApiResponse.ok(list.stream().map(this::toPaymentMap).toList());
    }

    @GetMapping("/payments/{paymentId}/receipt/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> downloadReceipt(@PathVariable Long paymentId) {
        Payment p = paymentRepository.findById(paymentId).orElseThrow(() -> AppException.notFound("Payment not found"));
        CustomUserDetails u = SecurityUtils.currentUser();
        if (u.hasRole("STUDENT") && !p.getStudent().getUser().getId().equals(u.getId())) throw AppException.forbidden("Access denied");
        if (u.hasRole("PARENT") && !studentParentRepository.existsByParentUserIdAndStudentId(u.getId(), p.getStudent().getId())) throw AppException.forbidden("Access denied");

        List<String[]> kv = List.of(
                new String[]{"Receipt Number", p.getReceiptNumber()},
                new String[]{"Payment Date", p.getPaymentDate().toString()},
                new String[]{"Student Name", p.getStudent().getUser().getFullName()},
                new String[]{"Student ID", p.getStudent().getStudentCode()},
                new String[]{"Fee Item", p.getStudentFee().getFeeStructure().getName()},
                new String[]{"Payment Method", p.getPaymentMethod()},
                new String[]{"Transaction Ref", p.getTransactionRef() == null ? "N/A" : p.getTransactionRef()},
                new String[]{"Amount Paid", "INR " + p.getAmount().toPlainString()},
                new String[]{"Remaining Balance", "INR " + p.getStudentFee().getPendingAmount().toPlainString()},
                new String[]{"Status", p.getVerificationStatus()}
        );
        byte[] pdf = exportService.buildDocumentPdf(
                p.getInstitution().getName(), "Official Fee Payment Receipt",
                kv, null, null, "This is a computer-generated receipt from Smart Student Management System."
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=receipt-" + p.getReceiptNumber() + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    private BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }

    private Map<String, Object> toFeeMap(StudentFee f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("studentId", f.getStudent().getId());
        m.put("studentCode", f.getStudent().getStudentCode());
        m.put("studentName", f.getStudent().getUser().getFullName());
        m.put("feeStructureName", f.getFeeStructure().getName());
        m.put("scholarshipName", f.getScholarship() != null ? f.getScholarship().getName() : null);
        m.put("grossAmount", f.getGrossAmount());
        m.put("concessionAmount", f.getConcessionAmount());
        m.put("netAmount", f.getNetAmount());
        m.put("paidAmount", f.getPaidAmount());
        m.put("pendingAmount", f.getPendingAmount());
        m.put("dueDate", f.getDueDate());
        m.put("status", f.getStatus());
        return m;
    }

    private Map<String, Object> toPaymentMap(Payment p) {
        return Map.of(
                "id", p.getId(), "receiptNumber", p.getReceiptNumber(),
                "studentName", p.getStudent().getUser().getFullName(),
                "studentCode", p.getStudent().getStudentCode(),
                "feeName", p.getStudentFee().getFeeStructure().getName(),
                "amount", p.getAmount(), "paymentMethod", p.getPaymentMethod(),
                "transactionRef", p.getTransactionRef() == null ? "" : p.getTransactionRef(),
                "paymentDate", p.getPaymentDate(), "verificationStatus", p.getVerificationStatus()
        );
    }
}
