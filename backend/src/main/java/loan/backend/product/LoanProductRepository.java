package loan.backend.product;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface LoanProductRepository
        extends JpaRepository<LoanProduct, Long>, JpaSpecificationExecutor<LoanProduct> {

    boolean existsByCode(String code);
}
