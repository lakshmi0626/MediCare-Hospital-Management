package com.medicare.repository;

import com.medicare.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    Optional<Department> findByCode(String code);
    List<Department> findByActiveTrueOrderByNameAsc();
    boolean existsByCode(String code);
    boolean existsByName(String name);
}
