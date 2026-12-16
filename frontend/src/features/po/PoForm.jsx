import { Link, useNavigate } from "react-router-dom";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { createPo, updatePo } from "@/api/pos";
import { Button, FormField, Input, Select } from "@/components/ui";
import { applyFieldErrors, getErrorMessage } from "@/lib/apiError";
import { toast } from "@/lib/toast";
import { PO_TYPES } from "@/types/po";
import {
    poFormSchema,
    poUpdateSchema,
    poFormDefaults,
    poToFormValues,
    toCreatePoRequest,
} from "./poSchema";

// The backend answers duplicates with 409 and only a message, no field name.
function conflictField(err) {
    if (err.response?.status !== 409) return null;
    const detail = err.response.data?.detail ?? "";
    if (/code/i.test(detail)) return "code";
    if (/registration/i.test(detail)) return "registrationNo";
    return null;
}

// One form for both modes: pass `po` to edit it, leave it out to create a new one.
export default function PoForm({ po }) {
    const isEdit = Boolean(po);
    const navigate = useNavigate();
    const queryClient = useQueryClient();

    const {
        register,
        handleSubmit,
        setError,
        formState: { errors },
    } = useForm({
        resolver: zodResolver(isEdit ? poUpdateSchema : poFormSchema),
        defaultValues: isEdit ? poToFormValues(po) : poFormDefaults,
    });

    const mutation = useMutation({
        mutationFn: (values) => {
            const body = toCreatePoRequest(values);
            return isEdit ? updatePo(po.id, body) : createPo(body);
        },
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ["pos"] });
            if (isEdit) queryClient.invalidateQueries({ queryKey: ["po", String(po.id)] });
            toast.success(isEdit ? "Partner organization updated" : "Partner organization created");
            navigate("/pos");
        },
        onError: (err) => {
            if (applyFieldErrors(err, setError)) return;
            const field = conflictField(err);
            if (field) {
                setError(field, { type: "server", message: err.response.data.detail });
                return;
            }
            toast.error(getErrorMessage(err));
        },
    });

    return (
        <div className="max-w-3xl">
            <h1 className="mb-4 text-2xl font-bold">
                {isEdit ? `Edit ${po.name}` : "New Partner Organization"}
            </h1>

            <form
                noValidate
                onSubmit={handleSubmit((values) => mutation.mutate(values))}
                className="space-y-4 rounded bg-white p-6 shadow"
            >
                <div className="grid gap-4 sm:grid-cols-2">
                    {isEdit ? (
                        <FormField label="Code" hint="The code cannot be changed.">
                            <Input value={po.code} disabled readOnly />
                        </FormField>
                    ) : (
                        <FormField label="Code" required error={errors.code?.message} hint="e.g. BRAC-01. Cannot be changed later.">
                            <Input {...register("code")} />
                        </FormField>
                    )}
                    <FormField label="Name" required error={errors.name?.message}>
                        <Input {...register("name")} />
                    </FormField>
                    <FormField label="Type" required error={errors.type?.message}>
                        <Select
                            placeholder="Choose..."
                            options={PO_TYPES.map((t) => ({ value: t, label: t }))}
                            {...register("type")}
                        />
                    </FormField>
                    <FormField label="Registration no." error={errors.registrationNo?.message}>
                        <Input {...register("registrationNo")} />
                    </FormField>
                    <FormField label="Division" error={errors.division?.message}>
                        <Input {...register("division")} />
                    </FormField>
                    <FormField label="District" required error={errors.district?.message}>
                        <Input {...register("district")} />
                    </FormField>
                    <FormField label="Upazila" error={errors.upazila?.message}>
                        <Input {...register("upazila")} />
                    </FormField>
                    <FormField label="Address" error={errors.address?.message}>
                        <Input {...register("address")} />
                    </FormField>
                    <FormField label="Contact name" error={errors.contactName?.message}>
                        <Input {...register("contactName")} />
                    </FormField>
                    <FormField label="Phone" error={errors.phone?.message}>
                        <Input type="tel" {...register("phone")} />
                    </FormField>
                    <FormField label="Email" required error={errors.email?.message}>
                        <Input type="email" {...register("email")} />
                    </FormField>
                    <FormField label="Website" error={errors.website?.message}>
                        <Input {...register("website")} />
                    </FormField>
                    <FormField label="Joined on" error={errors.joinedOn?.message}>
                        <Input type="date" {...register("joinedOn")} />
                    </FormField>
                    <FormField label="Credit limit (৳)" required={isEdit} error={errors.creditLimit?.message}>
                        <Input inputMode="decimal" {...register("creditLimit")} />
                    </FormField>
                </div>

                <div className="flex justify-end gap-2 pt-2">
                    <Link to="/pos">
                        <Button variant="secondary">Cancel</Button>
                    </Link>
                    <Button type="submit" loading={mutation.isPending}>
                        {isEdit ? "Save changes" : "Create"}
                    </Button>
                </div>
            </form>
        </div>
    );
}
