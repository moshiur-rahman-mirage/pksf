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

    /**
     * Loans. Field officers create applications; PO managers (and PKSF admins) decide.
     * The loan endpoints are not scoped to the user's own PO or branch yet, the same open item as above.
     */
    public static final String LOAN_READ =
            "hasAnyRole('PKSF_ADMIN','PKSF_VIEWER','AUDITOR','PO_MANAGER','FIELD_OFFICER')";

    public static final String LOAN_APPLY = "hasAnyRole('PKSF_ADMIN','FIELD_OFFICER')";

    public static final String LOAN_DECIDE = "hasAnyRole('PKSF_ADMIN','PO_MANAGER')";

    private AccessRules() {
    }
}
