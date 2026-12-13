package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.PlantHoliday;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlantHolidayRepository extends JpaRepository<PlantHoliday, Long> {
    List<PlantHoliday> findAllByOrderByHolidayDateAsc();
}
