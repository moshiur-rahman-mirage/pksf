import { z } from "zod";

const phone = z
    .string()
    .trim()
    .refine((v) => v === "" || /^\+?[0-9]{6,19}$/.test(v), "Invalid phone number (6-19 digits, optional +)");

const joinedOn = z
    .string()
    .trim()
    .refine((v) => v === "" || /^\d{4}-\d{2}-\d{2}$/.test(v), "Use a valid date");

const fullName = z.string().trim().min(1, "Full name is required").max(100, "Must be at most 100 characters");

export const officerCreateSchema = z.object({
    userId: z.string().trim().regex(/^\d+$/, "Enter the numeric user id"),
    employeeCode: z
        .string()
        .trim()
        .regex(/^[A-Z0-9_-]{2,20}$/, "2-20 characters: A-Z, 0-9, _ or -"),
    fullName,
    phone,
    joinedOn,
});

export const officerUpdateSchema = z.object({ fullName, phone, joinedOn });

export const officerCreateDefaults = { userId: "", employeeCode: "", fullName: "", phone: "", joinedOn: "" };

export function officerToFormValues(officer) {
    return {
        fullName: officer.fullName ?? "",
        phone: officer.phone ?? "",
        joinedOn: officer.joinedOn ?? "",
    };
}

// Empty strings are dropped (null = unchanged on the server). userId becomes a number.
export function toOfficerRequest(values) {
    const body = {};
    for (const [key, value] of Object.entries(values)) {
        if (value === "") continue;
        body[key] = key === "userId" ? Number(value) : value;
    }
    return body;
}
