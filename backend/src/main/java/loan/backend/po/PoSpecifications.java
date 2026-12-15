package loan.backend.po;

import org.springframework.data.jpa.domain.Specification;

public final class PoSpecifications {

    private PoSpecifications() {
    }

    /** Only the filters that are filled in are applied; no filters returns everything. */
    public static Specification<PO> search(String name, String code, String district, POStatus status) {
        Specification<PO> spec = (root, query, cb) -> cb.conjunction();

        if (hasText(name)) {
            spec = spec.and(contains("name", name));
        }
        if (hasText(code)) {
            spec = spec.and(contains("code", code));
        }
        if (hasText(district)) {
            spec = spec.and(contains("district", district));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        return spec;
    }

    private static Specification<PO> contains(String field, String value) {
        String pattern = "%" + value.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get(field)), pattern);
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
