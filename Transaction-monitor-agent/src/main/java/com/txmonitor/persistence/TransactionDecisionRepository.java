package com.txmonitor.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionDecisionRepository extends JpaRepository<TransactionDecision, String> {
}

