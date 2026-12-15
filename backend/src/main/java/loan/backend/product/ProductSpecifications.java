package loan.backend.product;

import org.springframework.data.jpa.domain.Specification;

public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    /** Only the filters that are filled in are applied; no filters returns everything. */
    public static Specification<LoanProduct> search(String name, String code, ProductStatus status,
                                                    InterestMethod method, InstallmentFrequency frequency) {
        Specification<LoanProduct> spec = (root, query, cb) -> cb.conjunction();

        if (hasText(name)) {
            spec = spec.and(contains("name", name));
        }
        if (hasText(code)) {
            spec = spec.and(contains("code", code));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (method != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("interestMethod"), method));
        }
        if (frequency != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("frequency"), frequency));
        }
        return spec;
    }

    private static Specification<LoanProduct> contains(String field, String value) {
        String pattern = "%" + value.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get(field)), pattern);
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
