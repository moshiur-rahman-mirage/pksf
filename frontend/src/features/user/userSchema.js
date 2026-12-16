import { z } from "zod";
import { ROLES } from "@/constants/roles";

const ROLE_LIST = Object.values(ROLES);

const email = z.string().trim().min(1, "Email is required").max(150, "Must be at most 150 characters").pipe(z.email("Enter a valid email"));
const password = z.string().min(8, "At least 8 characters").max(72, "At most 72 characters");
const role = z.enum(ROLE_LIST, { message: "Choose a role" });

export const userCreateSchema = z.object({
    username: z.string().trim().min(3, "At least 3 characters").max(20, "At most 20 characters"),
    email,
    password,
    role,
});

export const userUpdateSchema = z.object({ email, role, enabled: z.boolean() });

export const passwordSchema = z
    .object({ newPassword: password, confirm: z.string() })
    .refine((v) => v.newPassword === v.confirm, { path: ["confirm"], message: "Passwords do not match" });

export { ROLE_LIST };
