package loan.backend.officer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FieldOfficerRepository extends JpaRepository<FieldOfficer, Long> {
    Page<FieldOfficer> findByBranchId(Long branchId, Pageable pageable);
    boolean existsByUserId(Long userId);
    boolean existsByEmployeeCode(String employeeCode);
    Optional<FieldOfficer> findByUserUsername(String username);
}
