import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { getLoan, getLoanHistory, getLoanSchedule, submitLoan } from "@/api/loans";
import { useAuth } from "@/auth/AuthContext";
import { Breadcrumbs, Button, ErrorMessage, Spinner, StatusBadge } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { formatDate, formatMoney } from "@/lib/format";
import { canApplyLoan, canDecideLoan } from "@/lib/permissions";
import { toast } from "@/lib/toast";
import LoanActionModal from "./LoanActionModals";
import RepaymentsSection from "@/features/repayment/RepaymentsSection";

function Field({ label, value }) {
    return (
        <div>
            <dt className="text-xs uppercase text-gray-500">{label}</dt>
            <dd className="text-sm">{value || "-"}</dd>
        </div>
    );
}

function Timeline({ loanId }) {
    const { data, isLoading } = useQuery({
        queryKey: ["loan-history", loanId],
        queryFn: () => getLoanHistory(loanId),
    });
    if (isLoading) return <Spinner />;

    return (
        <ol className="space-y-4 border-l-2 border-gray-200 pl-4">
            {(data ?? []).map((e, i) => (
                <li key={i} className="relative">
                    <span className="absolute -left-[1.4rem] top-1 h-3 w-3 rounded-full bg-slate-700" aria-hidden="true" />
                    <div className="flex flex-wrap items-center gap-2 text-sm">
                        <StatusBadge status={e.toStatus} />
                        <span className="text-gray-600">
                            by {e.actor} · {formatDate(e.at)} {new Date(e.at).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}
                        </span>
                    </div>
                    {e.reason && <p className="mt-1 text-sm text-gray-700">“{e.reason}”</p>}
                </li>
            ))}
        </ol>
    );
}

function ScheduleSection({ loanId }) {
    const { data, isLoading } = useQuery({
        queryKey: ["loan-schedule", loanId],
        queryFn: () => getLoanSchedule(loanId),
    });
    if (isLoading) return <Spinner />;
    if (!data?.length) return <p className="text-sm text-gray-600">The schedule is created when the loan is disbursed.</p>;

    return (
        <div className="overflow-x-auto rounded border border-gray-200 bg-white">
            <table className="w-full text-right text-sm">
                <thead className="bg-gray-50 text-xs uppercase text-gray-600">
                    <tr>
                        <th className="px-3 py-2 text-left">No.</th>
                        <th className="px-3 py-2 text-left">Due</th>
                        <th className="px-3 py-2">Principal</th>
                        <th className="px-3 py-2">Interest</th>
                        <th className="px-3 py-2">Total</th>
                        <th className="px-3 py-2">Paid</th>
                        <th className="px-3 py-2">Outstanding</th>
                        <th className="px-3 py-2 text-left">Status</th>
                    </tr>
                </thead>
                <tbody>
                    {data.map((r) => (
                        <tr key={r.no} className="border-t border-gray-100">
                            <td className="px-3 py-2 text-left">{r.no}</td>
                            <td className="px-3 py-2 text-left">{formatDate(r.dueDate)}</td>
                            <td className="px-3 py-2">{formatMoney(r.principal)}</td>
                            <td className="px-3 py-2">{formatMoney(r.interest)}</td>
                            <td className="px-3 py-2">{formatMoney(r.total)}</td>
                            <td className="px-3 py-2">{formatMoney(r.paidAmount)}</td>
                            <td className="px-3 py-2">{formatMoney(r.outstanding)}</td>
                            <td className="px-3 py-2 text-left">{r.status}</td>
                        </tr>
                    ))}
                </tbody>
            </table>
        </div>
    );
}

export default function LoanDetailPage() {
    const { id } = useParams();
    const { user } = useAuth();
    const queryClient = useQueryClient();
    const [action, setAction] = useState(null);

    const { data: loan, isLoading, isError, error } = useQuery({
        queryKey: ["loan", id],
        queryFn: () => getLoan(id),
    });

    const submitMutation = useMutation({
        mutationFn: () => submitLoan(id),
        onSuccess: () => {
            ["loan", "loan-history"].forEach((k) => queryClient.invalidateQueries({ queryKey: [k, id] }));
            queryClient.invalidateQueries({ queryKey: ["loans"] });
            toast.success("Submitted for approval");
        },
        onError: (err) => toast.error(getErrorMessage(err)),
    });

    if (isLoading) return <Spinner size="lg" />;
    if (isError) {
        const notFound = error.response?.status === 404;
        return (
            <div>
                <ErrorMessage message={notFound ? "Loan not found." : getErrorMessage(error)} />
                <Link to="/loans" className="mt-4 inline-block text-blue-600 hover:underline">
                    Back to list
                </Link>
            </div>
        );
    }

    // An action shows only when the state machine allows it now AND the role may do it.
    const next = loan.nextStatuses;
    const apply = canApplyLoan(user?.role);
    const decide = canDecideLoan(user?.role);
    const isOwnApplication = user?.sub === loan.appliedBy;
    const showSchedule = loan.status === "DISBURSED" || loan.status === "CLOSED";

    return (
        <div className="space-y-6">
            <div>
                <Breadcrumbs
                    items={[
                        { label: "Loans", to: "/loans" },
                        { label: loan.memberName, to: `/members/${loan.memberId}` },
                        { label: loan.loanNo },
                    ]}
                />
                <div className="flex flex-wrap items-center justify-between gap-4">
                    <div className="flex items-center gap-3">
                        <h1 className="text-2xl font-bold">{loan.loanNo}</h1>
                        <StatusBadge status={loan.status} />
                    </div>

                    <div className="flex flex-wrap gap-2">
                        {apply && (loan.status === "DRAFT" || loan.status === "RETURNED") && (
                            <Button variant="secondary" onClick={() => setAction("edit")}>
                                Edit
                            </Button>
                        )}
                        {apply && next.includes("SUBMITTED") && (
                            <Button onClick={() => submitMutation.mutate()} loading={submitMutation.isPending}>
                                Submit for approval
                            </Button>
                        )}
                        {decide && next.includes("APPROVED") && (
                            <Button
                                onClick={() => setAction("approve")}
                                disabled={isOwnApplication}
                                title={isOwnApplication ? "You created this application, so someone else must approve it" : undefined}
                            >
                                Approve
                            </Button>
                        )}
                        {decide && next.includes("RETURNED") && (
                            <Button variant="secondary" onClick={() => setAction("return")}>
                                Return
                            </Button>
                        )}
                        {decide && next.includes("REJECTED") && (
                            <Button variant="danger" onClick={() => setAction("reject")}>
                                Reject
                            </Button>
                        )}
                        {decide && next.includes("DISBURSED") && <Button onClick={() => setAction("disburse")}>Disburse</Button>}
                    </div>
                </div>
                {decide && isOwnApplication && next.includes("APPROVED") && (
                    <p className="mt-2 text-sm text-amber-700">You created this application, so a different person must approve it.</p>
                )}
            </div>

            <dl className="grid gap-4 rounded bg-white p-6 shadow sm:grid-cols-2 lg:grid-cols-4">
                <Field label="Member" value={<Link to={`/members/${loan.memberId}`} className="text-blue-600 hover:underline">{loan.memberName} ({loan.memberNo})</Link>} />
                <Field label="Product" value={`${loan.productName} (${loan.productCode})`} />
                <Field label="Branch" value={loan.branchName} />
                <Field label="Rate / method" value={`${loan.ratePa}% ${loan.interestMethod}, ${loan.frequency}`} />
                <Field label="Requested" value={formatMoney(loan.requestedAmount)} />
                <Field label="Approved" value={loan.approvedAmount != null ? formatMoney(loan.approvedAmount) : "-"} />
                <Field label="Tenure" value={`${loan.tenure} installments`} />
                <Field label="Purpose" value={loan.purpose} />
                <Field label="Guarantor" value={`${loan.guarantorName}${loan.guarantorRelation ? ` (${loan.guarantorRelation})` : ""}`} />
                <Field label="Guarantor phone" value={loan.guarantorPhone} />
                <Field label="Applied by" value={loan.appliedBy} />
                <Field label="Disbursed" value={loan.disbursedOn ? `${formatDate(loan.disbursedOn)} · ${loan.disbursementMethod}` : "-"} />
                {loan.processingFee != null && <Field label="Processing fee" value={formatMoney(loan.processingFee)} />}
                {loan.totalInterest != null && <Field label="Total interest" value={formatMoney(loan.totalInterest)} />}
                {loan.totalPayable != null && <Field label="Total payable" value={formatMoney(loan.totalPayable)} />}
                {loan.decisionReason && <Field label="Decision reason" value={loan.decisionReason} />}
            </dl>

            <section>
                <h2 className="mb-3 text-lg font-semibold">Status timeline</h2>
                <Timeline loanId={id} />
            </section>

            {showSchedule && (
                <section>
                    <h2 className="mb-3 text-lg font-semibold">Repayment schedule</h2>
                    <ScheduleSection loanId={id} />
                </section>
            )}

            {showSchedule && <RepaymentsSection loan={loan} />}

            <LoanActionModal action={action} loan={loan} onClose={() => setAction(null)} />
        </div>
    );
}
