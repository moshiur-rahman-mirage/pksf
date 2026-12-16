import { z } from "zod";
import { PO_TYPES } from "@/types/po";

// Mirrors the backend CreatePoRequest. Form inputs always give strings,
// so optional fields use "" for "not filled in"; toCreatePoRequest() cleans that up.

const optional = (max) =>
    z.string().trim().max(max, `Must be at most ${max} characters`);

const emptyOr = (regex, message) =>
    z.string().trim().refine((v) => v === "" || regex.test(v), message);

export const poFormSchema = z.object({
    code: z
        .string()
        .trim()
        .regex(/^[A-Z0-9_-]{2,20}$/, "2-20 characters: A-Z, 0-9, _ or -"),
    name: z.string().trim().min(1, "Name is required").max(100, "Must be at most 100 characters"),
    type: z.enum(PO_TYPES, { message: "Choose a type" }),
    district: z.string().trim().min(1, "District is required").max(50, "Must be at most 50 characters"),
    email: z
        .string()
        .trim()
        .min(1, "Email is required")
        .max(100, "Must be at most 100 characters")
        .pipe(z.email("Enter a valid email")),

    registrationNo: optional(50),
    division: optional(50),
    upazila: optional(50),
    address: optional(255),
    contactName: optional(100),
    website: optional(100),
    phone: emptyOr(/^\+?[0-9]{7,15}$/, "Invalid phone number (7-15 digits, optional +)"),
    joinedOn: emptyOr(/^\d{4}-\d{2}-\d{2}$/, "Use a valid date"),
    creditLimit: emptyOr(/^\d{1,13}(\.\d{1,2})?$/, "A number 0 or more, up to 2 decimals"),
});

// Edit form: the code is immutable (not editable) and creditLimit is required on the backend PUT.
export const poUpdateSchema = poFormSchema.omit({ code: true }).extend({
    creditLimit: z
        .string()
        .trim()
        .regex(/^\d{1,13}(\.\d{1,2})?$/, "Required: a number 0 or more, up to 2 decimals"),
});

export const poFormDefaults = {
    code: "",
    name: "",
    type: "",
    district: "",
    email: "",
    registrationNo: "",
    division: "",
    upazila: "",
    address: "",
    contactName: "",
    website: "",
    phone: "",
    joinedOn: "",
    creditLimit: "",
};

// A Po from the API -> form values (strings; null becomes "").
export function poToFormValues(po) {
    const values = {};
    for (const key of Object.keys(poFormDefaults)) {
        values[key] = po[key] == null ? "" : String(po[key]);
    }
    return values;
}

// Form values (strings) -> request body: drop empty optionals, creditLimit becomes a number.
// Used for both create and update (the update schema just has no `code`).
export function toCreatePoRequest(values) {
    const body = {};
    for (const [key, value] of Object.entries(values)) {
        if (value === "") continue;
        body[key] = key === "creditLimit" ? Number(value) : value;
    }
    return body;
}
