package loan.backend.repayment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RepaymentRepository extends JpaRepository<Repayment, Long> {

    List<Repayment> findByLoanIdOrderByIdDesc(Long loanId);

    Optional<Repayment> findByLoanIdAndIdempotencyKey(Long loanId, String idempotencyKey);

    boolean existsByReversesId(Long reversesId);

    @Query(value = "select nextval('receipt_no_seq')", nativeQuery = true)
    long nextReceiptSeq();
}
