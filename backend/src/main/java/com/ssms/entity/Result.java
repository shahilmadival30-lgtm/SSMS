package com.ssms.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "results")
public class Result {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "institution_id")
    private Institution institution;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "examination_id")
    private Examination examination;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id")
    private Student student;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "semester_id")
    private Semester semester;
    @Column(name = "total_credits", nullable = false, precision = 5, scale = 1)
    private BigDecimal totalCredits = BigDecimal.ZERO;
    @Column(name = "earned_credits", nullable = false, precision = 5, scale = 1)
    private BigDecimal earnedCredits = BigDecimal.ZERO;
    @Column(name = "total_obtained", nullable = false, precision = 8, scale = 2)
    private BigDecimal totalObtained = BigDecimal.ZERO;
    @Column(name = "total_maximum", nullable = false, precision = 8, scale = 2)
    private BigDecimal totalMaximum = BigDecimal.ZERO;
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal percentage = BigDecimal.ZERO;
    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal sgpa = BigDecimal.ZERO;
    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal cgpa = BigDecimal.ZERO;
    @Column(name = "result_status", nullable = false, length = 20)
    private String resultStatus;
    @Column(nullable = false)
    private boolean published = false;
    @Column(name = "published_at")
    private Instant publishedAt;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PrePersist void onCreate() { createdAt = Instant.now(); updatedAt = Instant.now(); }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public Institution getInstitution() { return institution; }
    public void setInstitution(Institution institution) { this.institution = institution; }
    public Examination getExamination() { return examination; }
    public void setExamination(Examination examination) { this.examination = examination; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Semester getSemester() { return semester; }
    public void setSemester(Semester semester) { this.semester = semester; }
    public BigDecimal getTotalCredits() { return totalCredits; }
    public void setTotalCredits(BigDecimal totalCredits) { this.totalCredits = totalCredits; }
    public BigDecimal getEarnedCredits() { return earnedCredits; }
    public void setEarnedCredits(BigDecimal earnedCredits) { this.earnedCredits = earnedCredits; }
    public BigDecimal getTotalObtained() { return totalObtained; }
    public void setTotalObtained(BigDecimal totalObtained) { this.totalObtained = totalObtained; }
    public BigDecimal getTotalMaximum() { return totalMaximum; }
    public void setTotalMaximum(BigDecimal totalMaximum) { this.totalMaximum = totalMaximum; }
    public BigDecimal getPercentage() { return percentage; }
    public void setPercentage(BigDecimal percentage) { this.percentage = percentage; }
    public BigDecimal getSgpa() { return sgpa; }
    public void setSgpa(BigDecimal sgpa) { this.sgpa = sgpa; }
    public BigDecimal getCgpa() { return cgpa; }
    public void setCgpa(BigDecimal cgpa) { this.cgpa = cgpa; }
    public String getResultStatus() { return resultStatus; }
    public void setResultStatus(String resultStatus) { this.resultStatus = resultStatus; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
}
