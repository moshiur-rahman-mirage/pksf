import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { getDue, getRepayments, reverseRepayment } from "@/api/repayments";
import { useAuth } from "@/auth/AuthContext";
import { Badge, Button, ErrorMessage, FormField, Input, Modal, Spinner } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { formatDate, formatMoney } from "@/lib/format";
import { canApplyLoan, canDecideLoan } from "@/lib/permissions";
import { toast } from "@/lib/toast";
import PaymentForm from "./PaymentForm";

export function DueSummary({ due }) {
    return (
        <dl className="grid gap-3 rounded border border-gray-200 bg-gray-50 p-4 text-sm sm:grid-cols-4">
            <div>
                <dt className="text-xs uppercase text-gray-500">Outstanding</dt>
                <dd className="font-semibold">{formatMoney(due.outstanding)}</dd>
            </div>
            <div>
                <dt className="text-xs uppercase text-gray-500">Due now</dt>
                <dd className={`font-semibold ${Number(due.dueNow) > 0 ? "text-red-700" : ""}`}>{formatMoney(due.dueNow)}</dd>
            </div>
            <div>
                <dt className="text-xs uppercase text-gray-500">Next installment</dt>
                <dd>{due.nextInstallmentNo ? `#${due.nextInstallmentNo}, ${formatDate(due.nextDueDate)}` : "-"}</dd>
            </div>
            <div>
                <dt className="text-xs uppercase text-gray-500">Next amount</dt>
                <dd>{due.nextInstallmentRemaining != null ? formatMoney(due.nextInstallmentRemaining) : "-"}</dd>
            </div>
        </dl>
    );
}

function ReverseModal({ payment, onClose }) {
    const queryClient = useQueryClient();
    const [reason, setReason] = useState("");

    const mutation = useMutation({
        mutationFn: () => reverseRepayment(payment.id, reason.trim()),
        onSuccess: () => {
            ["loan", "loan-history", "loan-schedule", "repayments", "due"].forEach((k) =>
                queryClient.invalidateQueries({ queryKey: [k, String(payment.loanId)] })
            );
            queryClient.invalidateQueries({ queryKey: ["loans"] });
            toast.success(`Payment ${payment.receiptNo} reversed`);
            onClose();
        },
    });

    return (
        <Modal open={payment !== null} onClose={mutation.isPending ? () => {} : onClose} title="Reverse payment">
            {payment && (
                <form
                    noValidate
                    onSubmit={(e) => {
                        e.preventDefault();
                        mutation.mutate();
                    }}
                    className="space-y-4"
                >
                    <p>
                        Reverse <strong>{formatMoney(payment.amount)}</strong> ({payment.receiptNo})? The balance goes back up and the
                        original payment stays in the list, marked as reversed.
                    </p>
                    <FormField label="Reason" required>
                        <Input value={reason} maxLength={500} onChange={(e) => setReason(e.target.value)} />
                    </FormField>
                    {mutation.isError && <ErrorMessage message={getErrorMessage(mutation.error)} />}
                    <div className="flex justify-end gap-2">
                        <Button variant="secondary" onClick={onClose} disabled={mutation.isPending}>
                            Cancel
                        </Button>
                        <Button type="submit" variant="danger" loading={mutation.isPending} disabled={!reason.trim()}>
                            Reverse
                        </Button>
                    </div>
                </form>
            )}
        </Modal>
    );
}

// F11.1 history, F11.4 reverse (managers only), and the payment form for roles that record payments.
export default function RepaymentsSection({ loan }) {
    const { user } = useAuth();
    const [target, setTarget] = useState(null);
    const id = String(loan.id);

    const { data, isLoading, isError, error } = useQuery({
        queryKey: ["repayments", id],
        queryFn: () => getRepayments(loan.id),
    });
    const { data: due } = useQuery({
        queryKey: ["due", id],
        queryFn: () => getDue(loan.id),
    });

    const canRecord = canApplyLoan(user?.role) && loan.status === "DISBURSED";
    const canReverse = canDecideLoan(user?.role) && loan.status === "DISBURSED";

    return (
        <section className="space-y-4">
            <h2 className="text-lg font-semibold">Repayments</h2>

            {due && <DueSummary due={due} />}

            {canRecord && due && (
                <div className="rounded bg-white p-4 shadow">
                    <PaymentForm loanId={loan.id} due={due} />
                </div>
            )}

            {isLoading && <Spinner />}
            {isError && <ErrorMessage message={getErrorMessage(error)} />}
            {data && data.length === 0 && <p className="text-sm text-gray-600">No payments yet.</p>}

            {data && data.length > 0 && (
                <div className="overflow-x-auto rounded border border-gray-200 bg-white">
                    <table className="w-full text-left text-sm">
                        <thead className="bg-gray-50 text-xs uppercase text-gray-600">
                            <tr>
                                <th className="px-3 py-2">Receipt</th>
                                <th className="px-3 py-2">Date</th>
                                <th className="px-3 py-2">Type</th>
                                <th className="px-3 py-2 text-right">Amount</th>
                                <th className="px-3 py-2">Method</th>
                                <th className="px-3 py-2">Received by</th>
                                <th className="px-3 py-2">Note</th>
                                <th className="px-3 py-2" />
                            </tr>
                        </thead>
                        <tbody>
                            {data.map((p) => (
                                <tr key={p.id} className={`border-t border-gray-100 ${p.reversed ? "text-gray-400 line-through" : ""}`}>
                                    <td className="px-3 py-2">{p.receiptNo}</td>
                                    <td className="px-3 py-2">{formatDate(p.paidOn)}</td>
                                    <td className="px-3 py-2">
                                        <Badge color={p.type === "REVERSAL" ? "red" : "green"}>{p.type}</Badge>
                                    </td>
                                    <td className="px-3 py-2 text-right">
                                        {p.type === "REVERSAL" ? "-" : ""}
                                        {formatMoney(p.amount)}
                                    </td>
                                    <td className="px-3 py-2">{p.method}</td>
                                    <td className="px-3 py-2">{p.receivedBy}</td>
                                    <td className="px-3 py-2 no-underline">{p.reason ?? p.reference ?? ""}</td>
                                    <td className="px-3 py-2 text-right">
                                        {canReverse && p.type === "PAYMENT" && !p.reversed && (
                                            <button type="button" onClick={() => setTarget(p)} className="text-red-600 hover:underline">
                                                Reverse
                                            </button>
                                        )}
                                        {p.reversed && <span className="text-xs">reversed</span>}
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}

            <ReverseModal payment={target} onClose={() => setTarget(null)} />
        </section>
    );
}
