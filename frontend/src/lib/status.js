// Status text -> Badge color. Add new statuses here, in one place.
const STATUS_COLORS = {
    // general
    ACTIVE: "green",
    INACTIVE: "gray",
    // members
    BLACKLISTED: "red",
    EXITED: "yellow",
    // loans (later)
    DRAFT: "gray",
    SUBMITTED: "blue",
    RETURNED: "yellow",
    APPROVED: "green",
    REJECTED: "red",
    DISBURSED: "blue",
    CLOSED: "gray",
};

export function statusColor(status) {
    return STATUS_COLORS[status] ?? "gray";
}
