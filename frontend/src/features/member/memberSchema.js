import { z } from "zod";
import { GENDERS } from "@/types/member";

const optional = (max) => z.string().trim().max(max, `Must be at most ${max} characters`);

const phone = z
    .string()
    .trim()
    .regex(/^\+?[0-9]{7,15}$/, "Invalid phone number (7-15 digits, optional +)");

const dob = z
    .string()
    .trim()
    .min(1, "Date of birth is required")
    .regex(/^\d{4}-\d{2}-\d{2}$/, "Use a valid date")
    .refine((v) => v < new Date().toISOString().slice(0, 10), "Must be in the past");

const base = {
    branchId: z.string().trim().regex(/^\d+$/, "Choose a branch"),
    nameEn: z.string().trim().min(1, "Name is required").max(100, "Must be at most 100 characters"),
    nameBn: optional(100),
    fatherName: optional(100),
    dob,
    gender: z.enum(GENDERS, { message: "Choose a gender" }),
    phone,
    address: optional(255),
    occupation: optional(100),
    monthlyIncome: z
        .string()
        .trim()
        .refine((v) => v === "" || /^\d{1,10}(\.\d{1,2})?$/.test(v), "A number 0 or more, up to 2 decimals"),
};

export const memberCreateSchema = z.object({
    ...base,
    nid: z.string().trim().regex(/^([0-9]{10}|[0-9]{13}|[0-9]{17})$/, "NID must be 10, 13 or 17 digits"),
});

export const memberUpdateSchema = z.object(base);

export const memberFormDefaults = {
    branchId: "",
    nameEn: "",
    nameBn: "",
    fatherName: "",
    dob: "",
    gender: "",
    nid: "",
    phone: "",
    address: "",
    occupation: "",
    monthlyIncome: "",
};

export function memberToFormValues(member) {
    const values = {};
    for (const key of Object.keys(memberFormDefaults)) {
        values[key] = member[key] == null ? "" : String(member[key]);
    }
    return values;
}

// PUT is a full replacement on the backend, but empty optionals are simply left out.
export function toMemberRequest(values) {
    const body = {};
    for (const [key, value] of Object.entries(values)) {
        if (value === "") continue;
        if (key === "branchId") body[key] = Number(value);
        else if (key === "monthlyIncome") body[key] = Number(value);
        else body[key] = value;
    }
    return body;
}
