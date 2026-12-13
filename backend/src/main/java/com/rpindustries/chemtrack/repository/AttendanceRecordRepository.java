package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.AttendanceRecord;
import com.rpindustries.chemtrack.entity.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {
    List<AttendanceRecord> findAllByOrderByPunchInTimeDesc();
    List<AttendanceRecord> findByUsernameOrderByPunchInTimeDesc(String username);
    List<AttendanceRecord> findByUserIdInOrderByPunchInTimeDesc(List<Long> userIds);
    Optional<AttendanceRecord> findFirstByUserIdAndStatusOrderByPunchInTimeDesc(Long userId, AttendanceStatus status);
}
