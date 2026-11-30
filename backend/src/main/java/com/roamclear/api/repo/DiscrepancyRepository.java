package com.roamclear.api.repo;

import com.roamclear.api.model.DiscrepancyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DiscrepancyRepository extends JpaRepository<DiscrepancyEntity, Long> {
    List<DiscrepancyEntity> findByRunId(String runId);
}
