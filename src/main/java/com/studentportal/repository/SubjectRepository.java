package com.studentportal.repository;

import com.studentportal.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {

    List<Subject> findByStudentId(Long studentId);

    Optional<Subject> findByStudentIdAndCode(Long studentId, String code);

    @Query("SELECT s FROM Subject s LEFT JOIN FETCH s.attendanceRecord WHERE s.student.id = :studentId")
    List<Subject> findByStudentIdWithAttendance(Long studentId);

    @Query("SELECT s FROM Subject s LEFT JOIN FETCH s.markRecord WHERE s.student.id = :studentId")
    List<Subject> findByStudentIdWithMarks(Long studentId);
}
