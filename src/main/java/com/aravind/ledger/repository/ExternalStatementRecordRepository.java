package com.aravind.ledger.repository;

import com.aravind.ledger.entity.ExternalStatementRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ExternalStatementRecordRepository extends JpaRepository<ExternalStatementRecord, Long> {

    Optional<ExternalStatementRecord> findByReferenceId(Long referenceId);
}
