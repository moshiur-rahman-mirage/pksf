import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { createUser, updateUser } from "@/api/users";
import { Button, FormField, Input, Modal, Select } from "@/components/ui";
import { applyFieldErrors, getErrorMessage } from "@/lib/apiError";
import { toast } from "@/lib/toast";
import { ROLE_LIST, userCreateSchema, userUpdateSchema } from "./userSchema";

const roleOptions = ROLE_LIST.map((r) => ({ value: r, label: r }));

function UserForm({ user, onClose }) {
    const isEdit = Boolean(user);
    const queryClient = useQueryClient();

    const {
        register,
        handleSubmit,
        setError,
        formState: { errors },
    } = useForm({
        resolver: zodResolver(isEdit ? userUpdateSchema : userCreateSchema),
        defaultValues: isEdit
            ? { email: user.email, role: user.role, enabled: user.enabled }
            : { username: "", email: "", password: "", role: "" },
    });

    const mutation = useMutation({
        mutationFn: (values) => (isEdit ? updateUser(user.id, values) : createUser(values)),
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ["users"] });
            toast.success(isEdit ? "User updated" : "User created");
            onClose();
        },
        onError: (err) => {
            if (applyFieldErrors(err, setError)) return;
            const detail = err.response?.data?.detail ?? "";
            if (err.response?.status === 409) {
                const field = /email/i.test(detail) ? "email" : /user/i.test(detail) ? "username" : null;
                if (field && !(isEdit && field === "username")) {
                    setError(field, { type: "server", message: detail });
                    return;
                }
            }
            toast.error(getErrorMessage(err));
        },
    });

    return (
        <form noValidate onSubmit={handleSubmit((v) => mutation.mutate(v))} className="space-y-4">
            {isEdit ? (
                <FormField label="Username" hint="Cannot be changed.">
                    <Input value={user.username} disabled readOnly />
                </FormField>
            ) : (
                <FormField label="Username" required error={errors.username?.message}>
                    <Input autoComplete="off" {...register("username")} />
                </FormField>
            )}

            <FormField label="Email" required error={errors.email?.message}>
                <Input type="email" {...register("email")} />
            </FormField>

            {!isEdit && (
                <FormField label="Password" required error={errors.password?.message} hint="8 to 72 characters">
                    <Input type="password" autoComplete="new-password" {...register("password")} />
                </FormField>
            )}

            <FormField label="Role" required error={errors.role?.message}>
                <Select placeholder="Choose..." options={roleOptions} {...register("role")} />
            </FormField>

            {isEdit && (
                <label className="flex items-center gap-2 text-sm">
                    <input type="checkbox" {...register("enabled")} />
                    Account enabled
                </label>
            )}

            <div className="flex justify-end gap-2 pt-2">
                <Button variant="secondary" onClick={onClose} disabled={mutation.isPending}>
                    Cancel
                </Button>
                <Button type="submit" loading={mutation.isPending}>
                    {isEdit ? "Save changes" : "Create user"}
                </Button>
            </div>
        </form>
    );
}

export default function UserFormModal({ open, user, onClose }) {
    return (
        <Modal open={open} onClose={onClose} title={user ? `Edit ${user.username}` : "New user"}>
            <UserForm user={user} onClose={onClose} />
        </Modal>
    );
}
