package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.AlertNotification;
import com.rpindustries.chemtrack.entity.AlertType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertNotificationRepository extends JpaRepository<AlertNotification, Long> {
    List<AlertNotification> findByAcknowledgedFalseOrderByCreatedAtDesc();
    List<AlertNotification> findAllByOrderByCreatedAtDesc();
    boolean existsByAlertTypeAndChemicalIdAndLotNumberAndAcknowledgedFalse(
            AlertType alertType, String chemicalId, String lotNumber);
}
