import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { changeUserPassword } from "@/api/users";
import { Button, FormField, Input, Modal } from "@/components/ui";
import { applyFieldErrors, getErrorMessage } from "@/lib/apiError";
import { toast } from "@/lib/toast";
import { passwordSchema } from "./userSchema";

function PasswordForm({ user, onClose }) {
    const {
        register,
        handleSubmit,
        setError,
        formState: { errors },
    } = useForm({ resolver: zodResolver(passwordSchema), defaultValues: { newPassword: "", confirm: "" } });

    const mutation = useMutation({
        mutationFn: (v) => changeUserPassword(user.id, v.newPassword),
        onSuccess: () => {
            toast.success(`Password changed for ${user.username}`);
            onClose();
        },
        onError: (err) => {
            if (applyFieldErrors(err, setError)) return;
            toast.error(getErrorMessage(err));
        },
    });

    return (
        <form noValidate onSubmit={handleSubmit((v) => mutation.mutate(v))} className="space-y-4">
            <FormField label="New password" required error={errors.newPassword?.message} hint="8 to 72 characters">
                <Input type="password" autoComplete="new-password" {...register("newPassword")} />
            </FormField>
            <FormField label="Confirm password" required error={errors.confirm?.message}>
                <Input type="password" autoComplete="new-password" {...register("confirm")} />
            </FormField>
            <div className="flex justify-end gap-2 pt-2">
                <Button variant="secondary" onClick={onClose} disabled={mutation.isPending}>
                    Cancel
                </Button>
                <Button type="submit" loading={mutation.isPending}>
                    Change password
                </Button>
            </div>
        </form>
    );
}

export default function PasswordModal({ open, user, onClose }) {
    return (
        <Modal open={open} onClose={onClose} title={user ? `New password for ${user.username}` : "New password"}>
            {user && <PasswordForm user={user} onClose={onClose} />}
        </Modal>
    );
}
