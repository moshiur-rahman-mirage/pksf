// Backend errors are RFC 7807:  { title, status, detail, errors?: { field: "message" } }

const STATUS_MESSAGES = {
    400: "The request was not valid.",
    401: "You are not logged in or your session expired.",
    403: "You do not have permission to do that.",
    404: "That item was not found.",
    409: "That conflicts with existing data.",
    429: "Too many attempts. Please wait and try again.",
};

// One human-readable message for any error (axios error, network error, thrown Error).
export function getErrorMessage(err) {
    const response = err?.response;

    if (!response) {
        // axios sets `request` when it sent something but got no answer
        if (err?.request) return "Cannot reach the server. Check your connection.";
        return err?.message || "Something went wrong.";
    }

    const data = response.data;
    if (data && typeof data === "object") {
        if (data.detail) return data.detail;
        if (data.title) return data.title;
    }
    if (typeof data === "string" && data.trim()) return data;

    if (response.status >= 500) return "Server error. Please try again later.";
    return STATUS_MESSAGES[response.status] ?? "Something went wrong.";
}

// Field errors from the backend: { nid: "must be 10, 13 or 17 digits", ... }
export function getFieldErrors(err) {
    const errors = err?.response?.data?.errors;
    return errors && typeof errors === "object" && !Array.isArray(errors) ? errors : {};
}

// Marks react-hook-form fields with the backend's messages:
export function applyFieldErrors(err, setError) {
    const entries = Object.entries(getFieldErrors(err));
    entries.forEach(([field, message]) => {
        setError(field, { type: "server", message: String(message) });
    });
    return entries.length > 0;
}
