package loan.backend.config;

/**
 * Shared @PreAuthorize expressions.
 * PO_MANAGER and FIELD_OFFICER are left out until users carry a PO/branch
 * scope, otherwise they would see data outside their own PO or branch.
 */
public final class AccessRules {

    public static final String READ_ALL =
            "hasAnyRole('PKSF_ADMIN','PKSF_VIEWER','AUDITOR')";

    public static final String MANAGE_ALL = "hasRole('PKSF_ADMIN')";

    private AccessRules() {
    }
}
