import { ROLES } from "@/constants/roles";

// The backend has no menu table/endpoint yet. When it does, replace this list
// (or getMenuItems) with an API call; the Sidebar component won't need to change.
//
// `roles` mirrors the backend @PreAuthorize rules:
//   READ_ALL  = PKSF_ADMIN, PKSF_VIEWER, AUDITOR   (/pos, /members, /loan-products ...)
//   /users    = SUPER_ADMIN only
const READ_ALL = [ROLES.PKSF_ADMIN, ROLES.PKSF_VIEWER, ROLES.AUDITOR];

const MENU_ITEMS = [
    { label: "Dashboard", path: "/", roles: Object.values(ROLES) },
    { label: "Partner Organizations", path: "/pos", roles: READ_ALL },
    { label: "Members", path: "/members", roles: READ_ALL },
    { label: "Loan Products", path: "/products", roles: READ_ALL },
    { label: "Users", path: "/users", roles: [ROLES.SUPER_ADMIN] },
];

export function getMenuItems(role) {
    return MENU_ITEMS.filter((item) => item.roles.includes(role));
}
