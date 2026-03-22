package com.studentportal.repository;

import com.studentportal.entity.TimetableSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TimetableSlotRepository extends JpaRepository<TimetableSlot, Long> {

    List<TimetableSlot> findByStudentIdAndDayOfWeekOrderByPeriod(Long studentId, int dayOfWeek);

    List<TimetableSlot> findByStudentIdOrderByDayOfWeekAscPeriodAsc(Long studentId);

    @Modifying
    @Query("DELETE FROM TimetableSlot t WHERE t.student.id = :studentId")
    void deleteByStudentId(Long studentId);
}
