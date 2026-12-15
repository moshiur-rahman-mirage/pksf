package loan.backend.branch;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BranchRepository extends JpaRepository<Branch, Long> {

    @EntityGraph(attributePaths = "po")
    Page<Branch> findByPoId(Long poId, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "po")
    Optional<Branch> findById(Long id);

    boolean existsByPoIdAndCode(Long poId, String code);
}
