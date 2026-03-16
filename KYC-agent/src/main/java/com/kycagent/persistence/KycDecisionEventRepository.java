package com.kycagent.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface KycDecisionEventRepository extends JpaRepository<KycDecisionEvent, String> {
}

