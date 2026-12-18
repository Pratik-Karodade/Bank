package com.calderbridge.banking.onboarding.repository;

import com.calderbridge.banking.onboarding.domain.CustomerNote;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerNoteRepository extends JpaRepository<CustomerNote, Long> {
    @EntityGraph(attributePaths = "customer")
    List<CustomerNote> findByCustomerIdOrderByOccurredAtDesc(Long customerId);
}
