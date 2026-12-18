package com.calderbridge.banking.onboarding.repository;

import com.calderbridge.banking.onboarding.domain.Branch;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchRepository extends JpaRepository<Branch, Long> {
    Optional<Branch> findByBranchRef(String branchRef);
    List<Branch> findAllByOrderByNameAsc();
}
