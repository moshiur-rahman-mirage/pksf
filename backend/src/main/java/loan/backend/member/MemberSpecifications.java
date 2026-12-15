package loan.backend.member;

import org.springframework.data.jpa.domain.Specification;

public final class MemberSpecifications {

    private MemberSpecifications() {
    }

    /**
     * q matches name, member number, NID or phone (case-insensitive contains).
     * Only the filters that are filled in are applied.
     */
    public static Specification<Member> search(String q, Long branchId, MemberStatus status) {
        Specification<Member> spec = (root, query, cb) -> cb.conjunction();

        if (q != null && !q.isBlank()) {
            String pattern = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("nameEn")), pattern),
                    cb.like(cb.lower(root.get("nameBn")), pattern),
                    cb.like(cb.lower(root.get("memberNo")), pattern),
                    cb.like(root.get("nid"), pattern),
                    cb.like(root.get("phone"), pattern)
            ));
        }
        if (branchId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("branch").get("id"), branchId));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        return spec;
    }
}
