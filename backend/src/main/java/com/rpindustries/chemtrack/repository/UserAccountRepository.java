package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.Role;
import com.rpindustries.chemtrack.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByUsername(String username);
    Optional<UserAccount> findByEmail(String email);
    List<UserAccount> findByRole(Role role);
    long countByRole(Role role);
    List<UserAccount> findByReportingToUserId(Long reportingToUserId);
    List<UserAccount> findByAssignedShiftName(String shiftName);
}
