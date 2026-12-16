import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { searchLoans } from "@/api/loans";
import { searchMembers } from "@/api/members";
import { getDue } from "@/api/repayments";
import { Breadcrumbs, ErrorMessage, FormField, Input, Spinner, StatusBadge } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { formatMoney } from "@/lib/format";
import { maskNid } from "@/lib/nid";
import { useDebounce } from "@/lib/useDebounce";
import PaymentForm from "./PaymentForm";
import { DueSummary } from "./RepaymentsSection";

// F11.2 quick collect: search member -> pick loan -> see the amount due -> submit.
export default function CollectPage() {
    const [text, setText] = useState("");
    const [member, setMember] = useState(null);
    const [loanId, setLoanId] = useState(null);
    const q = useDebounce(text.trim());

    const members = useQuery({
        queryKey: ["members", "collect", q],
        queryFn: () => searchMembers({ q, size: 8 }),
        enabled: q.length >= 2 && !member,
    });

    const loans = useQuery({
        queryKey: ["loans", "collect", member?.id],
        queryFn: () => searchLoans({ memberId: member.id, status: "DISBURSED", size: 20 }),
        enabled: Boolean(member),
    });

    const due = useQuery({
        queryKey: ["due", String(loanId)],
        queryFn: () => getDue(loanId),
        enabled: Boolean(loanId),
    });

    const loan = loans.data?.content.find((l) => l.id === loanId);

    return (
        <div className="max-w-3xl space-y-6">
            <div>
                <Breadcrumbs items={[{ label: "Loans", to: "/loans" }, { label: "Collect payment" }]} />
                <h1 className="text-2xl font-bold">Collect payment</h1>
            </div>

            <section className="space-y-3 rounded bg-white p-6 shadow">
                <h2 className="font-semibold">1. Member</h2>
                {member ? (
                    <div className="flex items-center justify-between text-sm">
                        <span>
                            <strong>{member.nameEn}</strong> ({member.memberNo}) · {member.phone}
                        </span>
                        <button
                            type="button"
                            className="text-blue-600 hover:underline"
                            onClick={() => {
                                setMember(null);
                                setLoanId(null);
                            }}
                        >
                            Change
                        </button>
                    </div>
                ) : (
                    <>
                        <FormField label="Search" hint="Name, NID or phone (at least 2 characters)">
                            <Input type="search" value={text} onChange={(e) => setText(e.target.value)} autoComplete="off" />
                        </FormField>
                        {members.isFetching && <Spinner size="sm" />}
                        {members.isError && <ErrorMessage message={getErrorMessage(members.error)} />}
                        {q.length >= 2 && !members.isFetching && members.data?.content.length === 0 && (
                            <p className="text-sm text-gray-600">No member matches “{q}”.</p>
                        )}
                        <ul className="divide-y rounded border border-gray-200">
                            {(members.data?.content ?? []).map((m) => (
                                <li key={m.id}>
                                    <button type="button" className="w-full px-3 py-2 text-left text-sm hover:bg-gray-50" onClick={() => setMember(m)}>
                                        <span className="font-medium">{m.nameEn}</span>{" "}
                                        <span className="text-gray-500">
                                            {m.memberNo} · NID {maskNid(m.nid)} · {m.phone}
                                        </span>
                                    </button>
                                </li>
                            ))}
                        </ul>
                    </>
                )}
            </section>

            {member && (
                <section className="space-y-3 rounded bg-white p-6 shadow">
                    <h2 className="font-semibold">2. Loan</h2>
                    {loans.isLoading && <Spinner size="sm" />}
                    {loans.isError && <ErrorMessage message={getErrorMessage(loans.error)} />}
                    {loans.data?.content.length === 0 && <p className="text-sm text-gray-600">This member has no disbursed loan.</p>}
                    <div role="radiogroup" aria-label="Loan" className="space-y-2">
                        {(loans.data?.content ?? []).map((l) => (
                            <button
                                key={l.id}
                                type="button"
                                role="radio"
                                aria-checked={loanId === l.id}
                                onClick={() => setLoanId(l.id)}
                                className={`flex w-full items-center justify-between rounded border p-3 text-left text-sm hover:bg-gray-50 ${
                                    loanId === l.id ? "border-slate-800 ring-2 ring-slate-800" : "border-gray-300"
                                }`}
                            >
                                <span>
                                    {l.loanNo} · {l.productName}
                                </span>
                                <span className="flex items-center gap-3">
                                    {formatMoney(l.outstandingAmount)} left
                                    <StatusBadge status={l.status} />
                                </span>
                            </button>
                        ))}
                    </div>
                </section>
            )}

            {loan && (
                <section className="space-y-4 rounded bg-white p-6 shadow">
                    <h2 className="font-semibold">3. Payment</h2>
                    {due.isLoading && <Spinner size="sm" />}
                    {due.isError && <ErrorMessage message={getErrorMessage(due.error)} />}
                    {due.data && (
                        <>
                            <DueSummary due={due.data} />
                            <PaymentForm key={loan.id} loanId={loan.id} due={due.data} />
                            <Link to={`/loans/${loan.id}`} className="text-sm text-blue-600 hover:underline">
                                Open the loan page
                            </Link>
                        </>
                    )}
                </section>
            )}
        </div>
    );
}
