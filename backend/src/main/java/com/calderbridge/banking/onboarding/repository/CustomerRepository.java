package com.calderbridge.banking.onboarding.repository;

import com.calderbridge.banking.onboarding.domain.Customer;
import com.calderbridge.banking.onboarding.domain.CustomerStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    @EntityGraph(attributePaths = "branch")
    Optional<Customer> findByCustomerRef(String customerRef);

    @EntityGraph(attributePaths = "branch")
    Page<Customer> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "branch")
    Page<Customer> findByStatus(CustomerStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "branch")
    @Query("""
        select c from Customer c
        where lower(c.firstName) like lower(concat('%', :q, '%'))
           or lower(c.lastName)  like lower(concat('%', :q, '%'))
           or lower(c.email)     like lower(concat('%', :q, '%'))
        order by c.lastName asc, c.firstName asc
        """)
    List<Customer> search(@Param("q") String q);

    boolean existsByNationalInsuranceNumber(String nationalInsuranceNumber);

    @EntityGraph(attributePaths = "branch")
    List<Customer> findByBranchIdOrderByLastNameAscFirstNameAsc(Long branchId);

    @Query("""
        select new com.calderbridge.banking.onboarding.repository.BranchTotals(
            c.branch.id, count(c), coalesce(sum(c.openingDeposit), 0))
        from Customer c group by c.branch.id
        """)
    List<BranchTotals> totalsByBranch();

    @Query("""
        select new com.calderbridge.banking.onboarding.repository.BranchTotals(
            c.branch.id, count(c), coalesce(sum(c.openingDeposit), 0))
        from Customer c where c.branch.id = :branchId group by c.branch.id
        """)
    Optional<BranchTotals> totalsForBranch(@Param("branchId") Long branchId);

    @Query(value = "select next value for customer_ref_seq", nativeQuery = true)
    long nextCustomerSequence();
}
