// Shapes match the backend PoResponse / CreatePoRequest / UpdatePoRequest.

export const PO_TYPES = ["NGO", "MFI", "COOPERATIVE"];
export const PO_STATUSES = ["ACTIVE", "INACTIVE"];

// Sortable columns allowed by the backend (anything else is rejected).
export const PO_SORT_FIELDS = ["id", "code", "name", "district", "type", "status", "joinedOn", "createdAt"];
