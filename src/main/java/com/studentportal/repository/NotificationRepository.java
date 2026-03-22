package com.studentportal.repository;

import com.studentportal.entity.Notification;
import com.studentportal.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByStudentOrderByTimestampDesc(Student student);
}
