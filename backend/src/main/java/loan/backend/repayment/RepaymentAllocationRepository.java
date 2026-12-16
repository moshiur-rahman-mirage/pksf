package loan.backend.repayment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface RepaymentAllocationRepository extends JpaRepository<RepaymentAllocation, Long> {

    List<RepaymentAllocation> findByRepaymentIdOrderByInstallmentNo(Long repaymentId);

    List<RepaymentAllocation> findByRepaymentIdInOrderByInstallmentNo(Collection<Long> repaymentIds);
}
