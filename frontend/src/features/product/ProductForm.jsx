import { Link, useNavigate } from "react-router-dom";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { createProduct, updateProduct } from "@/api/products";
import { Button, FormField, Input, Select } from "@/components/ui";
import { applyFieldErrors, getErrorMessage } from "@/lib/apiError";
import { toast } from "@/lib/toast";
import { ELIGIBLE_GENDERS, FREQUENCIES, INTEREST_METHODS } from "@/types/product";
import {
    productCreateSchema,
    productFormDefaults,
    productToFormValues,
    productUpdateSchema,
    toProductRequest,
} from "./productSchema";

const toOptions = (list) => list.map((v) => ({ value: v, label: v }));

export default function ProductForm({ product }) {
    const isEdit = Boolean(product);
    const navigate = useNavigate();
    const queryClient = useQueryClient();

    const {
        register,
        handleSubmit,
        setError,
        formState: { errors },
    } = useForm({
        resolver: zodResolver(isEdit ? productUpdateSchema : productCreateSchema),
        defaultValues: isEdit ? productToFormValues(product) : productFormDefaults,
    });

    const mutation = useMutation({
        mutationFn: (values) => {
            const body = toProductRequest(values);
            if (isEdit) {
                // PUT: fields left out are "unchanged", so send the optional ones the user cleared as-is
                return updateProduct(product.id, body);
            }
            return createProduct(body);
        },
        onSuccess: (saved) => {
            queryClient.invalidateQueries({ queryKey: ["products"] });
            queryClient.invalidateQueries({ queryKey: ["product", String(saved.id)] });
            toast.success(isEdit ? "Product updated" : "Product created");
            navigate(`/products/${saved.id}`);
        },
        onError: (err) => {
            if (applyFieldErrors(err, setError)) return;
            const detail = err.response?.data?.detail ?? "";
            if (err.response?.status === 409 && /code/i.test(detail)) {
                setError("code", { type: "server", message: detail });
                return;
            }
            toast.error(getErrorMessage(err));
        },
    });

    return (
        <div className="max-w-3xl">
            <h1 className="mb-4 text-2xl font-bold">{isEdit ? `Edit ${product.name}` : "New Loan Product"}</h1>

            <form
                noValidate
                onSubmit={handleSubmit((v) => mutation.mutate(v))}
                className="space-y-4 rounded bg-white p-6 shadow"
            >
                <div className="grid gap-4 sm:grid-cols-2">
                    {isEdit ? (
                        <FormField label="Code" hint="The code cannot be changed.">
                            <Input value={product.code} disabled readOnly />
                        </FormField>
                    ) : (
                        <FormField label="Code" required error={errors.code?.message}>
                            <Input {...register("code")} />
                        </FormField>
                    )}
                    <FormField label="Name" required error={errors.name?.message}>
                        <Input {...register("name")} />
                    </FormField>

                    {isEdit ? (
                        <>
                            <FormField label="Interest method" hint="Cannot be changed.">
                                <Input value={product.interestMethod} disabled readOnly />
                            </FormField>
                            <FormField label="Frequency" hint="Cannot be changed.">
                                <Input value={product.frequency} disabled readOnly />
                            </FormField>
                        </>
                    ) : (
                        <>
                            <FormField label="Interest method" required error={errors.interestMethod?.message}>
                                <Select placeholder="Choose..." options={toOptions(INTEREST_METHODS)} {...register("interestMethod")} />
                            </FormField>
                            <FormField label="Frequency" required error={errors.frequency?.message}>
                                <Select placeholder="Choose..." options={toOptions(FREQUENCIES)} {...register("frequency")} />
                            </FormField>
                        </>
                    )}

                    <FormField label="Min amount (৳)" required error={errors.minAmount?.message}>
                        <Input inputMode="decimal" {...register("minAmount")} />
                    </FormField>
                    <FormField label="Max amount (৳)" required error={errors.maxAmount?.message}>
                        <Input inputMode="decimal" {...register("maxAmount")} />
                    </FormField>
                    <FormField label="Interest rate (% per year)" required error={errors.ratePa?.message}>
                        <Input inputMode="decimal" {...register("ratePa")} />
                    </FormField>
                    <FormField
                        label="Allowed tenures"
                        required
                        error={errors.allowedTenures?.message}
                        hint="Number of installments, e.g. 12, 24, 36"
                    >
                        <Input {...register("allowedTenures")} />
                    </FormField>
                    <FormField label="Processing fee (%)" error={errors.processingFeePct?.message}>
                        <Input inputMode="decimal" {...register("processingFeePct")} />
                    </FormField>
                    <FormField label="Late fee (%)" error={errors.lateFeePct?.message}>
                        <Input inputMode="decimal" {...register("lateFeePct")} />
                    </FormField>
                    <FormField label="Grace days" error={errors.graceDays?.message}>
                        <Input inputMode="numeric" {...register("graceDays")} />
                    </FormField>
                    <FormField label="Eligible gender" error={errors.eligibleGender?.message}>
                        <Select placeholder="Any" options={toOptions(ELIGIBLE_GENDERS)} {...register("eligibleGender")} />
                    </FormField>
                    <FormField label="Min age" error={errors.minAge?.message}>
                        <Input inputMode="numeric" {...register("minAge")} />
                    </FormField>
                    <FormField label="Max age" error={errors.maxAge?.message}>
                        <Input inputMode="numeric" {...register("maxAge")} />
                    </FormField>
                </div>

                <div className="flex justify-end gap-2 pt-2">
                    <Link to={isEdit ? `/products/${product.id}` : "/products"}>
                        <Button variant="secondary">Cancel</Button>
                    </Link>
                    <Button type="submit" loading={mutation.isPending}>
                        {isEdit ? "Save changes" : "Create product"}
                    </Button>
                </div>
            </form>
        </div>
    );
}
