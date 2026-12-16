package loan.backend.loan;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

import java.util.List;

public interface LoanScheduleRepository extends JpaRepository<LoanSchedule, Long> {

    List<LoanSchedule> findByLoanIdOrderByInstallmentNo(Long loanId);

    @Query("select distinct s.loan.id from LoanSchedule s "
            + "where s.status = 'PENDING' and s.dueDate < :today and s.loan.status = :loanStatus")
    List<Long> findLoanIdsWithPendingDueBefore(@Param("today") LocalDate today,
                                               @Param("loanStatus") LoanStatus loanStatus);
}
