import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { createOfficer, updateOfficer } from "@/api/officers";
import { Button, FormField, Input, Modal } from "@/components/ui";
import { applyFieldErrors, getErrorMessage } from "@/lib/apiError";
import { toast } from "@/lib/toast";
import {
    officerCreateDefaults,
    officerCreateSchema,
    officerToFormValues,
    officerUpdateSchema,
    toOfficerRequest,
} from "./officerSchema";

// 400/409 answers carry only a message, so pick the field from its words.
function messageField(err) {
    const status = err.response?.status;
    if (status !== 409 && status !== 400) return null;
    const detail = err.response.data?.detail ?? "";
    if (/employee code/i.test(detail)) return "employeeCode";
    if (/user/i.test(detail)) return "userId";
    return null;
}

function OfficerForm({ branchId, officer, onClose }) {
    const isEdit = Boolean(officer);
    const queryClient = useQueryClient();

    const {
        register,
        handleSubmit,
        setError,
        formState: { errors },
    } = useForm({
        resolver: zodResolver(isEdit ? officerUpdateSchema : officerCreateSchema),
        defaultValues: isEdit ? officerToFormValues(officer) : officerCreateDefaults,
    });

    const mutation = useMutation({
        mutationFn: (values) => {
            const body = toOfficerRequest(values);
            return isEdit ? updateOfficer(officer.id, body) : createOfficer(branchId, body);
        },
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ["officers"] });
            toast.success(isEdit ? "Officer updated" : "Officer created");
            onClose();
        },
        onError: (err) => {
            if (applyFieldErrors(err, setError)) return;
            const field = isEdit ? null : messageField(err);
            if (field) {
                setError(field, { type: "server", message: err.response.data.detail });
                return;
            }
            toast.error(getErrorMessage(err));
        },
    });

    return (
        <form noValidate onSubmit={handleSubmit((v) => mutation.mutate(v))} className="space-y-4">
            {isEdit ? (
                <>
                    <FormField label="Employee code" hint="Cannot be changed.">
                        <Input value={officer.employeeCode} disabled readOnly />
                    </FormField>
                    <FormField label="User" hint="Cannot be changed.">
                        <Input value={officer.username ?? officer.userId} disabled readOnly />
                    </FormField>
                </>
            ) : (
                <>
                    <FormField
                        label="User ID"
                        required
                        error={errors.userId?.message}
                        hint="Id of an existing user with the FIELD_OFFICER role."
                    >
                        <Input inputMode="numeric" {...register("userId")} />
                    </FormField>
                    <FormField label="Employee code" required error={errors.employeeCode?.message}>
                        <Input {...register("employeeCode")} />
                    </FormField>
                </>
            )}

            <FormField label="Full name" required error={errors.fullName?.message}>
                <Input {...register("fullName")} />
            </FormField>

            <FormField label="Phone" error={errors.phone?.message}>
                <Input type="tel" {...register("phone")} />
            </FormField>

            <FormField label="Joined on" error={errors.joinedOn?.message}>
                <Input type="date" {...register("joinedOn")} />
            </FormField>

            <div className="flex justify-end gap-2 pt-2">
                <Button variant="secondary" onClick={onClose} disabled={mutation.isPending}>
                    Cancel
                </Button>
                <Button type="submit" loading={mutation.isPending}>
                    {isEdit ? "Save changes" : "Create officer"}
                </Button>
            </div>
        </form>
    );
}

export default function OfficerFormModal({ open, branchId, officer, onClose }) {
    return (
        <Modal open={open} onClose={onClose} title={officer ? `Edit ${officer.fullName}` : "New field officer"}>
            <OfficerForm branchId={branchId} officer={officer} onClose={onClose} />
        </Modal>
    );
}
