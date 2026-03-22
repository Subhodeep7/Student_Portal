package com.studentportal.repository;

import com.studentportal.entity.MarkRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MarkRecordRepository extends JpaRepository<MarkRecord, Long> {
    Optional<MarkRecord> findBySubjectId(Long subjectId);
}
