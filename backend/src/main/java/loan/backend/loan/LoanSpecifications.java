package loan.backend.loan;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class LoanSpecifications {

    private LoanSpecifications() {
    }

    /** q matches the loan number or the member's name / member number (case-insensitive, contains). */
    public static Specification<Loan> search(String q, LoanStatus status, Long memberId,
                                             Long branchId, Long productId) {
        return (root, query, cb) -> {
            List<Predicate> all = new ArrayList<>();

            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                var member = root.join("member");
                all.add(cb.or(
                        cb.like(cb.lower(root.get("loanNo")), like),
                        cb.like(cb.lower(member.get("nameEn")), like),
                        cb.like(cb.lower(member.get("memberNo")), like)));
            }
            if (status != null) all.add(cb.equal(root.get("status"), status));
            if (memberId != null) all.add(cb.equal(root.get("member").get("id"), memberId));
            if (branchId != null) all.add(cb.equal(root.get("branch").get("id"), branchId));
            if (productId != null) all.add(cb.equal(root.get("product").get("id"), productId));

            return cb.and(all.toArray(new Predicate[0]));
        };
    }
}
