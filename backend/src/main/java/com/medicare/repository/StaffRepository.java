package com.medicare.repository;

import com.medicare.entity.Staff;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StaffRepository extends JpaRepository<Staff, Long> {
    Optional<Staff> findByUserId(Long userId);
    List<Staff> findByStaffRoleIgnoreCase(String staffRole);
    long countByActiveTrue();
    boolean existsByStaffCode(String staffCode);
}
