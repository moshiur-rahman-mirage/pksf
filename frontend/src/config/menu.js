import { ROLES } from "@/constants/roles";
import { LOAN_APPLY_ROLES, LOAN_READ_ROLES } from "@/lib/permissions";

// The backend has no menu table/endpoint yet. When it does, replace this list
const READ_ALL = [ROLES.PKSF_ADMIN, ROLES.PKSF_VIEWER, ROLES.AUDITOR];

const MENU_ITEMS = [
    { label: "Dashboard", path: "/", roles: Object.values(ROLES) },
    { label: "Partner Organizations", path: "/pos", roles: READ_ALL },
    { label: "Members", path: "/members", roles: READ_ALL },
    { label: "Loans", path: "/loans", roles: LOAN_READ_ROLES },
    { label: "Collect payment", path: "/collect", roles: LOAN_APPLY_ROLES },
    { label: "Loan Products", path: "/products", roles: READ_ALL },
    { label: "Users", path: "/users", roles: [ROLES.SUPER_ADMIN] },
];

export function getMenuItems(role) {
    return MENU_ITEMS.filter((item) => item.roles.includes(role));
}
