package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.ShiftHandover;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShiftHandoverRepository extends JpaRepository<ShiftHandover, Long> {
    List<ShiftHandover> findAllByOrderByCreatedAtDesc();
    List<ShiftHandover> findByShiftNameOrderByCreatedAtDesc(String shiftName);
}
