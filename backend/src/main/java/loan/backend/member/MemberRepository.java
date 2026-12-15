package loan.backend.member;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long>, JpaSpecificationExecutor<Member> {

    @Override
    @EntityGraph(attributePaths = "branch")
    Page<Member> findAll(Specification<Member> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "branch")
    Optional<Member> findById(Long id);

    boolean existsByNid(String nid);

    @Query(value = "select nextval('member_no_seq')", nativeQuery = true)
    long nextMemberSeq();
}
