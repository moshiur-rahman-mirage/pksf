import { z } from "zod";
import { BRANCH_STATUSES } from "@/types/branch";

const dateOrEmpty = z
    .string()
    .trim()
    .refine((v) => v === "" || /^\d{4}-\d{2}-\d{2}$/.test(v), "Use a valid date");

const address = z.string().trim().max(255, "Must be at most 255 characters");

export const branchCreateSchema = z.object({
    code: z
        .string()
        .trim()
        .regex(/^[A-Z0-9_-]{2,20}$/, "2-20 characters: A-Z, 0-9, _ or -"),
    name: z.string().trim().min(1, "Name is required").max(100, "Must be at most 100 characters"),
    address,
    openedOn: dateOrEmpty,
});

export const branchUpdateSchema = z.object({
    name: z.string().trim().min(1, "Name is required").max(100, "Must be at most 100 characters"),
    address,
    openedOn: dateOrEmpty,
    status: z.enum(BRANCH_STATUSES),
});

export const branchCreateDefaults = { code: "", name: "", address: "", openedOn: "" };

export function branchToFormValues(branch) {
    return {
        name: branch.name ?? "",
        address: branch.address ?? "",
        openedOn: branch.openedOn ?? "",
        status: branch.status,
    };
}

// Drop empty strings: on create they mean "not given", on update the backend reads them as "unchanged".
export function toBranchRequest(values) {
    const body = {};
    for (const [key, value] of Object.entries(values)) {
        if (value !== "") body[key] = value;
    }
    return body;
}