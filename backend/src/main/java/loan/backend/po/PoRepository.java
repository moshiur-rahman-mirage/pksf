package loan.backend.po;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PoRepository extends JpaRepository<PO, Long>, JpaSpecificationExecutor<PO> {

    boolean existsByCode(String code);

    boolean existsByRegistrationNo(String registrationNo);

    boolean existsByRegistrationNoAndIdNot(String registrationNo, Long id);
}
