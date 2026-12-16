import { ErrorMessage, FormField, Input, Select, Spinner } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import ScheduleTable from "@/features/product/ScheduleTable";
import { usePreview } from "@/features/product/usePreview";

export default function TermsStep({ product, amount, tenure, errors, onChange }) {
    const { data, isFetching, isError, error, valid } = usePreview(product.id, { amount, tenure, startDate: "" });

    return (
        <div className="space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
                <FormField
                    label="Amount (৳)"
                    required
                    error={errors.amount}
                    hint={`${product.minAmount} to ${product.maxAmount}`}
                >
                    <Input inputMode="decimal" value={amount} onChange={(e) => onChange({ amount: e.target.value })} />
                </FormField>
                <FormField label="Tenure (installments)" required error={errors.tenure}>
                    <Select
                        value={tenure}
                        onChange={(e) => onChange({ tenure: e.target.value })}
                        options={(product.allowedTenures ?? []).map((t) => ({ value: t, label: String(t) }))}
                    />
                </FormField>
            </div>

            <div className="relative min-h-10">
                {isFetching && (
                    <div className="absolute right-2 top-0">
                        <Spinner size="sm" />
                    </div>
                )}
                {!valid && <p className="text-sm text-gray-500">The schedule preview appears when the amount is valid.</p>}
                {isError && <ErrorMessage message={getErrorMessage(error)} />}
                {valid && data && !isError && <ScheduleTable preview={data} />}
            </div>
        </div>
    );
}
