// Mirrors the backend: only PKSF_ADMIN may create/update POs or change their status.
// Hiding buttons is cosmetic. The server still returns 403 to everyone else.
export const PO_MANAGER_ROLES = ["PKSF_ADMIN"];

export function canManagePos(role) {
    return PO_MANAGER_ROLES.includes(role);
}

// /users is SUPER_ADMIN only on the backend.
export const USER_ADMIN_ROLES = ["SUPER_ADMIN"];

// Loans (backend AccessRules): field officers apply, PO managers decide, PKSF admins do both.
export const LOAN_READ_ROLES = ["PKSF_ADMIN", "PKSF_VIEWER", "AUDITOR", "PO_MANAGER", "FIELD_OFFICER"];
export const LOAN_APPLY_ROLES = ["PKSF_ADMIN", "FIELD_OFFICER"];
export const LOAN_DECIDE_ROLES = ["PKSF_ADMIN", "PO_MANAGER"];

export const canApplyLoan = (role) => LOAN_APPLY_ROLES.includes(role);
export const canDecideLoan = (role) => LOAN_DECIDE_ROLES.includes(role);
