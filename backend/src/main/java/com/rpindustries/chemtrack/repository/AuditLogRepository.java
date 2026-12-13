package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.AuditAction;
import com.rpindustries.chemtrack.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AuditLogRepository extends Repository<AuditLog, Long> {

    AuditLog save(AuditLog auditLog);

    Optional<AuditLog> findTopByOrderByIdDesc();

    List<AuditLog> findAllByOrderByIdAsc();

    @Query("SELECT a FROM AuditLog a WHERE " +
           "(:actor IS NULL OR LOWER(a.actorUsername) LIKE LOWER(CONCAT('%', :actor, '%'))) " +
           "AND (:action IS NULL OR a.action = :action) " +
           "AND (:entityType IS NULL OR LOWER(a.entityType) LIKE LOWER(CONCAT('%', :entityType, '%'))) " +
           "AND (:fromDt IS NULL OR a.createdAt >= :fromDt) " +
           "AND (:toDt IS NULL OR a.createdAt <= :toDt) " +
           "ORDER BY a.id DESC")
    Page<AuditLog> searchLogs(@Param("actor") String actor,
                              @Param("action") AuditAction action,
                              @Param("entityType") String entityType,
                              @Param("fromDt") LocalDateTime fromDt,
                              @Param("toDt") LocalDateTime toDt,
                              Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE " +
           "(:actor IS NULL OR LOWER(a.actorUsername) LIKE LOWER(CONCAT('%', :actor, '%'))) " +
           "AND (:action IS NULL OR a.action = :action) " +
           "AND (:entityType IS NULL OR LOWER(a.entityType) LIKE LOWER(CONCAT('%', :entityType, '%'))) " +
           "AND (:fromDt IS NULL OR a.createdAt >= :fromDt) " +
           "AND (:toDt IS NULL OR a.createdAt <= :toDt) " +
           "ORDER BY a.id DESC")
    List<AuditLog> searchLogsAll(@Param("actor") String actor,
                                 @Param("action") AuditAction action,
                                 @Param("entityType") String entityType,
                                 @Param("fromDt") LocalDateTime fromDt,
                                 @Param("toDt") LocalDateTime toDt);
}
