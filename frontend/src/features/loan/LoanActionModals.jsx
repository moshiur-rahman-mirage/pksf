import { useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { approveLoan, disburseLoan, rejectLoan, returnLoan, updateLoan } from "@/api/loans";
import { Button, ErrorMessage, FormField, Input, Modal, Select } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { formatMoney } from "@/lib/format";
import { toast } from "@/lib/toast";
import { DISBURSEMENT_METHODS } from "@/types/loan";
import { validateReview } from "./wizardState";

// One mutation per action. A 409 (state machine, maker-checker, ...) is shown inside the dialog,
// so the user reads the reason next to the button they just pressed.
function useLoanAction(loan, fn, doneMessage, onClose) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: fn,
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ["loan", String(loan.id)] });
            queryClient.invalidateQueries({ queryKey: ["loan-history", String(loan.id)] });
            queryClient.invalidateQueries({ queryKey: ["loan-schedule", String(loan.id)] });
            queryClient.invalidateQueries({ queryKey: ["loans"] });
            toast.success(doneMessage);
            onClose();
        },
    });
}

function Footer({ onClose, pending, label, variant = "primary", disabled }) {
    return (
        <div className="mt-6 flex justify-end gap-2">
            <Button variant="secondary" onClick={onClose} disabled={pending}>
                Cancel
            </Button>
            <Button type="submit" variant={variant} loading={pending} disabled={disabled}>
                {label}
            </Button>
        </div>
    );
}

function ApproveForm({ loan, onClose }) {
    const [amount, setAmount] = useState("");
    const mutation = useLoanAction(
        loan,
        () => approveLoan(loan.id, amount.trim() ? { approvedAmount: Number(amount) } : {}),
        "Loan approved",
        onClose
    );
    const invalid = amount.trim() !== "" && !/^\d{1,13}(\.\d{1,2})?$/.test(amount.trim());

    return (
        <form
            noValidate
            onSubmit={(e) => {
                e.preventDefault();
                mutation.mutate();
            }}
            className="space-y-4"
        >
            <p>
                Requested amount: <strong>{formatMoney(loan.requestedAmount)}</strong>. Leave the field empty to approve it
                in full, or enter a lower amount.
            </p>
            <FormField label="Approved amount (৳)" error={invalid ? "Enter a valid amount" : undefined}>
                <Input inputMode="decimal" value={amount} onChange={(e) => setAmount(e.target.value)} />
            </FormField>
            {mutation.isError && <ErrorMessage message={getErrorMessage(mutation.error)} />}
            <Footer onClose={onClose} pending={mutation.isPending} label="Approve" disabled={invalid} />
        </form>
    );
}

function ReasonForm({ loan, onClose, fn, label, variant, doneMessage }) {
    const [reason, setReason] = useState("");
    const mutation = useLoanAction(loan, () => fn(loan.id, reason.trim()), doneMessage, onClose);

    return (
        <form
            noValidate
            onSubmit={(e) => {
                e.preventDefault();
                mutation.mutate();
            }}
            className="space-y-4"
        >
            <FormField label="Reason" required hint="Visible in the loan history.">
                <Input value={reason} maxLength={500} onChange={(e) => setReason(e.target.value)} />
            </FormField>
            {mutation.isError && <ErrorMessage message={getErrorMessage(mutation.error)} />}
            <Footer onClose={onClose} pending={mutation.isPending} label={label} variant={variant} disabled={!reason.trim()} />
        </form>
    );
}

function DisburseForm({ loan, onClose }) {
    const [method, setMethod] = useState("CASH");
    const [reference, setReference] = useState("");
    const [date, setDate] = useState("");
    const mutation = useLoanAction(
        loan,
        () =>
            disburseLoan(loan.id, {
                method,
                ...(reference.trim() ? { reference: reference.trim() } : {}),
                ...(date ? { date } : {}),
            }),
        "Loan disbursed and schedule created",
        onClose
    );

    return (
        <form
            noValidate
            onSubmit={(e) => {
                e.preventDefault();
                mutation.mutate();
            }}
            className="space-y-4"
        >
            <p>
                Disburse <strong>{formatMoney(loan.approvedAmount ?? loan.requestedAmount)}</strong>. The repayment schedule is
                created now and cannot be undone.
            </p>
            <FormField label="Method" required>
                <Select
                    value={method}
                    onChange={(e) => setMethod(e.target.value)}
                    options={DISBURSEMENT_METHODS.map((m) => ({ value: m, label: m }))}
                />
            </FormField>
            <FormField label="Reference">
                <Input value={reference} maxLength={100} onChange={(e) => setReference(e.target.value)} />
            </FormField>
            <FormField label="Date" hint="Default: today. The first installment is due one period later.">
                <Input type="date" value={date} max={new Date().toISOString().slice(0, 10)} onChange={(e) => setDate(e.target.value)} />
            </FormField>
            {mutation.isError && <ErrorMessage message={getErrorMessage(mutation.error)} />}
            <Footer onClose={onClose} pending={mutation.isPending} label="Disburse" />
        </form>
    );
}

function EditForm({ loan, onClose }) {
    const [values, setValues] = useState({
        amount: String(loan.requestedAmount),
        tenure: String(loan.tenure),
        purpose: loan.purpose,
        guarantorName: loan.guarantorName,
        guarantorPhone: loan.guarantorPhone,
        guarantorRelation: loan.guarantorRelation ?? "",
    });
    const [errors, setErrors] = useState({});
    const set = (patch) => setValues((v) => ({ ...v, ...patch }));

    const mutation = useLoanAction(
        loan,
        () =>
            updateLoan(loan.id, {
                amount: Number(values.amount),
                tenure: Number(values.tenure),
                purpose: values.purpose.trim(),
                guarantorName: values.guarantorName.trim(),
                guarantorPhone: values.guarantorPhone,
                ...(values.guarantorRelation.trim() ? { guarantorRelation: values.guarantorRelation.trim() } : {}),
            }),
        "Application updated",
        onClose
    );

    function submit(e) {
        e.preventDefault();
        const found = validateReview(values);
        if (!/^\d{1,13}(\.\d{1,2})?$/.test(values.amount) || Number(values.amount) <= 0) found.amount = "Enter a valid amount";
        if (!/^\d+$/.test(values.tenure) || Number(values.tenure) < 1) found.tenure = "Enter a whole number";
        setErrors(found);
        if (Object.keys(found).length === 0) mutation.mutate();
    }

    return (
        <form noValidate onSubmit={submit} className="space-y-3">
            <FormField label="Amount (৳)" required error={errors.amount}>
                <Input inputMode="decimal" value={values.amount} onChange={(e) => set({ amount: e.target.value })} />
            </FormField>
            <FormField label="Tenure (installments)" required error={errors.tenure}>
                <Input inputMode="numeric" value={values.tenure} onChange={(e) => set({ tenure: e.target.value })} />
            </FormField>
            <FormField label="Purpose" required error={errors.purpose}>
                <Input value={values.purpose} onChange={(e) => set({ purpose: e.target.value })} />
            </FormField>
            <FormField label="Guarantor name" required error={errors.guarantorName}>
                <Input value={values.guarantorName} onChange={(e) => set({ guarantorName: e.target.value })} />
            </FormField>
            <FormField label="Guarantor phone" required error={errors.guarantorPhone}>
                <Input type="tel" value={values.guarantorPhone} onChange={(e) => set({ guarantorPhone: e.target.value })} />
            </FormField>
            <FormField label="Relation" error={errors.guarantorRelation}>
                <Input value={values.guarantorRelation} onChange={(e) => set({ guarantorRelation: e.target.value })} />
            </FormField>
            {mutation.isError && <ErrorMessage message={getErrorMessage(mutation.error)} />}
            <Footer onClose={onClose} pending={mutation.isPending} label="Save changes" />
        </form>
    );
}

const TITLES = {
    approve: "Approve loan",
    reject: "Reject loan",
    return: "Return for correction",
    disburse: "Disburse loan",
    edit: "Edit application",
};

// action: null | "approve" | "reject" | "return" | "disburse" | "edit"
export default function LoanActionModal({ action, loan, onClose }) {
    return (
        <Modal open={action !== null} onClose={onClose} title={TITLES[action] ?? ""}>
            {action === "approve" && <ApproveForm loan={loan} onClose={onClose} />}
            {action === "reject" && (
                <ReasonForm loan={loan} onClose={onClose} fn={rejectLoan} label="Reject" variant="danger" doneMessage="Loan rejected" />
            )}
            {action === "return" && (
                <ReasonForm loan={loan} onClose={onClose} fn={returnLoan} label="Return" doneMessage="Loan returned for correction" />
            )}
            {action === "disburse" && <DisburseForm loan={loan} onClose={onClose} />}
            {action === "edit" && <EditForm loan={loan} onClose={onClose} />}
        </Modal>
    );
}
