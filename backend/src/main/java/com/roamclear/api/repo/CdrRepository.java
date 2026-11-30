package com.roamclear.api.repo;

import com.roamclear.api.model.CdrEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CdrRepository extends JpaRepository<CdrEntity, Long> {
    boolean existsByRecordId(String recordId);
}
