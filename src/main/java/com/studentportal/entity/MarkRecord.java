package com.studentportal.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "mark_records")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarkRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false, unique = true)
    private Subject subject;

    @Column(precision = 5, scale = 2)
    private BigDecimal cat1;

    @Column(precision = 5, scale = 2)
    private BigDecimal cat2;

    @Column(name = "model_exam", precision = 5, scale = 2)
    private BigDecimal modelExam;

    @Column(name = "final_exam", precision = 5, scale = 2)
    private BigDecimal finalExam;

    @Column(precision = 5, scale = 2)
    private BigDecimal total;

    @Column(length = 5)
    private String grade;

    @Column(name = "grade_point", precision = 4, scale = 2)
    private BigDecimal gradePoint;

    @Column(name = "last_updated", nullable = false)
    private LocalDateTime lastUpdated;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        lastUpdated = LocalDateTime.now();
    }
}
