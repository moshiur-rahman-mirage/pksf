import { z } from "zod";
import { ELIGIBLE_GENDERS, FREQUENCIES, INTEREST_METHODS } from "@/types/product";

// Money and rates stay as strings in the form; they become numbers only when the request is built.
// The browser never adds or multiplies money. The backend does the maths with BigDecimal.
const money = (label) =>
    z.string().trim().regex(/^\d{1,13}(\.\d{1,2})?$/, `${label}: a number with up to 2 decimals`);

const percent = (label, required) => {
    const rule = z
        .string()
        .trim()
        .refine((v) => v === "" || (/^\d{1,3}(\.\d{1,2})?$/.test(v) && Number(v) <= 100), `${label}: 0 to 100`);
    return required ? rule.refine((v) => v !== "", `${label} is required`) : rule;
};

const intOrEmpty = (label, max) =>
    z
        .string()
        .trim()
        .refine((v) => v === "" || (/^\d+$/.test(v) && Number(v) <= max), `${label}: 0 to ${max}`);

const tenures = z
    .string()
    .trim()
    .min(1, "Enter at least one tenure")
    .refine((v) => v.split(",").every((t) => /^\d+$/.test(t.trim()) && Number(t) >= 1 && Number(t) <= 520), "Use whole numbers 1-520 separated by commas");

const fields = {
    name: z.string().trim().min(1, "Name is required").max(100, "Must be at most 100 characters"),
    minAmount: money("Min amount"),
    maxAmount: money("Max amount"),
    ratePa: percent("Rate", true),
    allowedTenures: tenures,
    processingFeePct: percent("Processing fee", false),
    lateFeePct: percent("Late fee", false),
    graceDays: intOrEmpty("Grace days", 365),
    minAge: intOrEmpty("Min age", 120),
    maxAge: intOrEmpty("Max age", 120),
    eligibleGender: z.string(),
};

function checkRanges(v, ctx) {
    if (v.minAmount && v.maxAmount && Number(v.minAmount) > Number(v.maxAmount)) {
        ctx.addIssue({ code: "custom", path: ["maxAmount"], message: "Must be at least the min amount" });
    }
    if (v.minAmount && Number(v.minAmount) <= 0) {
        ctx.addIssue({ code: "custom", path: ["minAmount"], message: "Must be greater than 0" });
    }
    if (v.ratePa && Number(v.ratePa) <= 0) {
        ctx.addIssue({ code: "custom", path: ["ratePa"], message: "Must be greater than 0" });
    }
    if (v.minAge !== "" && v.maxAge !== "" && Number(v.maxAge) < Number(v.minAge)) {
        ctx.addIssue({ code: "custom", path: ["maxAge"], message: "Must be at least the min age" });
    }
}

export const productCreateSchema = z
    .object({
        ...fields,
        code: z.string().trim().regex(/^[A-Z0-9_-]{2,20}$/, "2-20 characters: A-Z, 0-9, _ or -"),
        interestMethod: z.enum(INTEREST_METHODS, { message: "Choose a method" }),
        frequency: z.enum(FREQUENCIES, { message: "Choose a frequency" }),
    })
    .superRefine(checkRanges);

export const productUpdateSchema = z.object(fields).superRefine(checkRanges);

export const productFormDefaults = {
    code: "",
    name: "",
    minAmount: "",
    maxAmount: "",
    ratePa: "",
    interestMethod: "",
    frequency: "",
    allowedTenures: "",
    processingFeePct: "",
    lateFeePct: "",
    graceDays: "",
    minAge: "",
    maxAge: "",
    eligibleGender: "",
};

export function productToFormValues(p) {
    const values = {};
    for (const key of Object.keys(productFormDefaults)) {
        const v = p[key];
        if (key === "allowedTenures") values[key] = (v ?? []).join(", ");
        else values[key] = v == null ? "" : String(v);
    }
    return values;
}

const NUMERIC = ["minAmount", "maxAmount", "ratePa", "processingFeePct", "lateFeePct", "graceDays", "minAge", "maxAge"];

export function toProductRequest(values) {
    const body = {};
    for (const [key, value] of Object.entries(values)) {
        if (value === "") continue;
        if (key === "allowedTenures") body[key] = value.split(",").map((t) => Number(t.trim()));
        else if (NUMERIC.includes(key)) body[key] = Number(value);
        else body[key] = value;
    }
    return body;
}

export { ELIGIBLE_GENDERS };
