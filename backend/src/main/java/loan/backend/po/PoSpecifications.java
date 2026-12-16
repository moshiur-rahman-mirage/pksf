package loan.backend.po;

import org.springframework.data.jpa.domain.Specification;

public final class PoSpecifications {

    private PoSpecifications() {
    }

    /**
     * q matches name, code or district (case-insensitive contains).
     * Only the filters that are filled in are applied; no filters returns everything.
     */
    public static Specification<PO> search(String q, String name, String code, String district, POStatus status) {
        Specification<PO> spec = (root, query, cb) -> cb.conjunction();

        if (hasText(q)) {
            String pattern = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("code")), pattern),
                    cb.like(cb.lower(root.get("district")), pattern)
            ));
        }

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
