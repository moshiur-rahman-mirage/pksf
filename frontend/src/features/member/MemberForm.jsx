import { Link, useNavigate } from "react-router-dom";
import { useForm, useWatch } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { createMember, updateMember } from "@/api/members";
import { Button, FormField, Input, Select } from "@/components/ui";
import { applyFieldErrors, getErrorMessage } from "@/lib/apiError";
import { toast } from "@/lib/toast";
import { GENDERS } from "@/types/member";
import BranchPicker from "@/features/branch/BranchPicker";
import {
    memberCreateSchema,
    memberFormDefaults,
    memberToFormValues,
    memberUpdateSchema,
    toMemberRequest,
} from "./memberSchema";

export default function MemberForm({ member }) {
    const isEdit = Boolean(member);
    const navigate = useNavigate();
    const queryClient = useQueryClient();

    const {
        register,
        handleSubmit,
        setError,
        setValue,
        control,
        formState: { errors },
    } = useForm({
        resolver: zodResolver(isEdit ? memberUpdateSchema : memberCreateSchema),
        defaultValues: isEdit ? memberToFormValues(member) : memberFormDefaults,
    });

    const branchId = useWatch({ control, name: "branchId" });

    const mutation = useMutation({
        mutationFn: (values) => {
            const body = toMemberRequest(values);
            return isEdit ? updateMember(member.id, body) : createMember(body);
        },
        onSuccess: (saved) => {
            queryClient.invalidateQueries({ queryKey: ["members"] });
            queryClient.invalidateQueries({ queryKey: ["member", String(saved.id)] });
            toast.success(isEdit ? "Member updated" : "Member created");
            navigate(`/members/${saved.id}`);
        },
        onError: (err) => {
            if (applyFieldErrors(err, setError)) return;
            const detail = err.response?.data?.detail ?? "";
            if (err.response?.status === 409 && /nid/i.test(detail)) {
                setError("nid", { type: "server", message: detail });
                return;
            }
            toast.error(getErrorMessage(err));
        },
    });

    return (
        <div className="max-w-3xl">
            <h1 className="mb-4 text-2xl font-bold">{isEdit ? `Edit ${member.nameEn}` : "New Member"}</h1>

            <form
                noValidate
                onSubmit={handleSubmit((v) => mutation.mutate(v))}
                className="space-y-4 rounded bg-white p-6 shadow"
            >
                <div className="grid gap-4 sm:grid-cols-2">
                    <BranchPicker
                        branchId={branchId}
                        initialBranchId={isEdit ? member.branchId : undefined}
                        error={errors.branchId?.message}
                        onChange={(v) => setValue("branchId", v, { shouldValidate: true })}
                    />

                    <FormField label="Name (English)" required error={errors.nameEn?.message}>
                        <Input {...register("nameEn")} />
                    </FormField>
                    <FormField label="Name (Bangla)" error={errors.nameBn?.message}>
                        <Input {...register("nameBn")} />
                    </FormField>
                    <FormField label="Father's name" error={errors.fatherName?.message}>
                        <Input {...register("fatherName")} />
                    </FormField>
                    <FormField label="Date of birth" required error={errors.dob?.message}>
                        <Input type="date" {...register("dob")} />
                    </FormField>
                    <FormField label="Gender" required error={errors.gender?.message}>
                        <Select
                            placeholder="Choose..."
                            options={GENDERS.map((g) => ({ value: g, label: g }))}
                            {...register("gender")}
                        />
                    </FormField>

                    {isEdit ? (
                        <FormField label="NID" hint="The NID cannot be changed.">
                            <Input value={member.nid} disabled readOnly />
                        </FormField>
                    ) : (
                        <FormField label="NID" required error={errors.nid?.message} hint="10, 13 or 17 digits">
                            <Input inputMode="numeric" {...register("nid")} />
                        </FormField>
                    )}

                    <FormField label="Phone" required error={errors.phone?.message}>
                        <Input type="tel" {...register("phone")} />
                    </FormField>
                    <FormField label="Address" error={errors.address?.message}>
                        <Input {...register("address")} />
                    </FormField>
                    <FormField label="Occupation" error={errors.occupation?.message}>
                        <Input {...register("occupation")} />
                    </FormField>
                    <FormField label="Monthly income (৳)" error={errors.monthlyIncome?.message}>
                        <Input inputMode="decimal" {...register("monthlyIncome")} />
                    </FormField>
                </div>

                <div className="flex justify-end gap-2 pt-2">
                    <Link to={isEdit ? `/members/${member.id}` : "/members"}>
                        <Button variant="secondary">Cancel</Button>
                    </Link>
                    <Button type="submit" loading={mutation.isPending}>
                        {isEdit ? "Save changes" : "Create member"}
                    </Button>
                </div>
            </form>
        </div>
    );
}
