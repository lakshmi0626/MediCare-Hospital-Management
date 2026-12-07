package com.medicare.repository;

import com.medicare.entity.LabTestCatalog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LabTestCatalogRepository extends JpaRepository<LabTestCatalog, Long> {
    List<LabTestCatalog> findByActiveTrueOrderByNameAsc();
}
