package loan.backend.user.enums;


public enum UserRole {

    /** Manages users and system settings. Global. */
    SUPER_ADMIN,

    /** Manages POs and products, views all data. Global. */
    PKSF_ADMIN,

    /** Read-only reports and dashboard. Global. */
    PKSF_VIEWER,

    /** Approves loans, manages branches and officers of own PO. Own PO only. */
    PO_MANAGER,

    /** Registers members and applications, records repayments. Own branch only. */
    FIELD_OFFICER,

    /** Read-only, including the audit log. Global. */
    AUDITOR
}
