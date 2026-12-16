import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { createBranch, updateBranch } from "@/api/branches";
import { Button, FormField, Input, Modal, Select } from "@/components/ui";
import { applyFieldErrors, getErrorMessage } from "@/lib/apiError";
import { toast } from "@/lib/toast";
import { BRANCH_STATUSES } from "@/types/branch";
import {
    branchCreateDefaults,
    branchCreateSchema,
    branchToFormValues,
    branchUpdateSchema,
    toBranchRequest,
} from "./branchSchema"

function BranchForm({ poId, branch, onClose }) {
    const isEdit = Boolean(branch);
    const queryClient = useQueryClient();

    const {
        register,
        handleSubmit,
        setError,
        formState: { errors },
    } = useForm({
        resolver: zodResolver(isEdit ? branchUpdateSchema : branchCreateSchema),
        defaultValues: isEdit ? branchToFormValues(branch) : branchCreateDefaults,
    });

    const mutation = useMutation({
        mutationFn: (values) => {
            const body = toBranchRequest(values);
            return isEdit ? updateBranch(branch.id, body) : createBranch(poId, body);
        },
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ["branches"] });
            if (isEdit) queryClient.invalidateQueries({ queryKey: ["branch", String(branch.id)] });
            toast.success(isEdit ? "Branch updated" : "Branch created");
            onClose();
        },
        onError: (err) => {
            if (applyFieldErrors(err, setError)) return;
            // 409 has only a message. A duplicate code belongs on the code field.
            if (err.response?.status === 409 && /code/i.test(err.response.data?.detail ?? "")) {
                setError("code", { type: "server", message: err.response.data.detail });
                return;
            }
            toast.error(getErrorMessage(err));
        },
    });

    return (
        <form noValidate onSubmit={handleSubmit((v) => mutation.mutate(v))} className="space-y-4">
            {isEdit ? (
                <FormField label="Code" hint="The code cannot be changed.">
                    <Input value={branch.code} disabled readOnly />
                </FormField>
            ) : (
                <FormField label="Code" required error={errors.code?.message} hint="Unique inside this PO, e.g. DHK-01">
                    <Input {...register("code")} />
                </FormField>
            )}

            <FormField label="Name" required error={errors.name?.message}>
                <Input {...register("name")} />
            </FormField>

            <FormField label="Address" error={errors.address?.message}>
                <Input {...register("address")} />
            </FormField>

            <FormField label="Opened on" error={errors.openedOn?.message}>
                <Input type="date" {...register("openedOn")} />
            </FormField>

            {isEdit && (
                <FormField label="Status" required error={errors.status?.message}>
                    <Select options={BRANCH_STATUSES.map((s) => ({ value: s, label: s }))} {...register("status")} />
                </FormField>
            )}

            <div className="flex justify-end gap-2 pt-2">
                <Button variant="secondary" onClick={onClose} disabled={mutation.isPending}>
                    Cancel
                </Button>
                <Button type="submit" loading={mutation.isPending}>
                    {isEdit ? "Save changes" : "Create branch"}
                </Button>
            </div>
        </form>
    );
}

// branch = null/undefined -> create mode. open is controlled by the parent.
export default function BranchFormModal({ open, poId, branch, onClose }) {
    return (
        <Modal open={open} onClose={onClose} title={branch ? `Edit ${branch.name}` : "New branch"}>
            <BranchForm poId={poId} branch={branch} onClose={onClose} />
        </Modal>
    );
}