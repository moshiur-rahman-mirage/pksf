package loan.backend.loan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoanEventRepository extends JpaRepository<LoanEvent, Long> {

    List<LoanEvent> findByLoanIdOrderByIdAsc(Long loanId);
}
