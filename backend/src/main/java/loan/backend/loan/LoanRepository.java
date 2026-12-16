package loan.backend.loan;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;

import java.util.Collection;
import java.util.Optional;

public interface LoanRepository extends JpaRepository<Loan, Long>, JpaSpecificationExecutor<Loan> {

    @Override
    @EntityGraph(attributePaths = {"member", "product", "branch"})
    Page<Loan> findAll(Specification<Loan> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"member", "product", "branch"})
    Optional<Loan> findById(Long id);

    /** Row lock (SELECT ... FOR UPDATE): payments on one loan run one after the other (FR-RP-08). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Loan l where l.id = :id")
    Optional<Loan> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);

    long countByMemberIdAndStatusIn(Long memberId, Collection<LoanStatus> statuses);

    @Query(value = "select nextval('loan_no_seq')", nativeQuery = true)
    long nextLoanSeq();
}
