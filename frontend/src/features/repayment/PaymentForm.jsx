import { useRef, useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { recordRepayment } from "@/api/repayments";
import { Button, ErrorMessage, FormField, Input, Select } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { toast } from "@/lib/toast";
import { PAYMENT_METHODS, validatePayment } from "./paymentRules";

// One Idempotency-Key per "attempt". It is kept while the request is pending or has failed, so a double click
// or a retry sends the SAME key and the server records one payment. After a success a new key is made.
export default function PaymentForm({ loanId, due, onDone }) {
    const queryClient = useQueryClient();
    const keyRef = useRef(crypto.randomUUID());
    const [values, setValues] = useState({ amount: "", method: "CASH", reference: "" });
    const [errors, setErrors] = useState({});
    const set = (patch) => setValues((v) => ({ ...v, ...patch }));

    const mutation = useMutation({
        mutationFn: () =>
            recordRepayment(
                loanId,
                {
                    amount: Number(values.amount),
                    method: values.method,
                    ...(values.reference.trim() ? { reference: values.reference.trim() } : {}),
                },
                keyRef.current
            ),
        onSuccess: (payment) => {
            keyRef.current = crypto.randomUUID();
            ["loan", "loan-history", "loan-schedule", "repayments", "due"].forEach((k) =>
                queryClient.invalidateQueries({ queryKey: [k, String(loanId)] })
            );
            queryClient.invalidateQueries({ queryKey: ["loans"] });
            toast.success(`Receipt ${payment.receiptNo} recorded`);
            setValues({ amount: "", method: "CASH", reference: "" });
            onDone?.(payment);
        },
    });

    function submit(e) {
        e.preventDefault();
        if (mutation.isPending) return;
        const found = validatePayment(values, due?.outstanding);
        setErrors(found);
        if (Object.keys(found).length === 0) mutation.mutate();
    }

    return (
        <form noValidate onSubmit={submit} className="space-y-4">
            <div className="grid gap-4 sm:grid-cols-3">
                <FormField label="Amount (৳)" required error={errors.amount}>
                    <Input inputMode="decimal" value={values.amount} onChange={(e) => set({ amount: e.target.value })} />
                </FormField>
                <FormField label="Method" required>
                    <Select
                        value={values.method}
                        onChange={(e) => set({ method: e.target.value })}
                        options={PAYMENT_METHODS.map((m) => ({ value: m, label: m }))}
                    />
                </FormField>
                <FormField label="Reference">
                    <Input value={values.reference} maxLength={100} onChange={(e) => set({ reference: e.target.value })} />
                </FormField>
            </div>
            {mutation.isError && <ErrorMessage message={getErrorMessage(mutation.error)} />}
            <Button type="submit" loading={mutation.isPending}>
                Record payment
            </Button>
        </form>
    );
}
