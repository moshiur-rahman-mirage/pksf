import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { changeMemberStatus, getMember } from "@/api/members";
import { useAuth } from "@/auth/AuthContext";
import { Breadcrumbs, Button, ErrorMessage, Modal, Select, Spinner, StatusBadge } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { formatDate, formatMoney } from "@/lib/format";
import { canManagePos } from "@/lib/permissions";
import { toast } from "@/lib/toast";
import { MEMBER_STATUSES } from "@/types/member";
import MemberLoans from "./MemberLoans";

function Field({ label, value }) {
    return (
        <div>
            <dt className="text-xs uppercase text-gray-500">{label}</dt>
            <dd className="text-sm">{value || "-"}</dd>
        </div>
    );
}

const TABS = [
    { key: "details", label: "Details" },
    { key: "loans", label: "Loans" },
    { key: "savings", label: "Savings" },
];

export default function MemberDetailPage() {
    const { id } = useParams();
    const { user } = useAuth();
    const queryClient = useQueryClient();
    const [tab, setTab] = useState("details");
    const [statusOpen, setStatusOpen] = useState(false);
    const [newStatus, setNewStatus] = useState("");

    const { data: member, isLoading, isError, error } = useQuery({
        queryKey: ["member", id],
        queryFn: () => getMember(id),
    });

    const statusMutation = useMutation({
        mutationFn: () => changeMemberStatus(id, newStatus),
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ["member", id] });
            queryClient.invalidateQueries({ queryKey: ["members"] });
            toast.success(`Status changed to ${newStatus}`);
            setStatusOpen(false);
        },
        onError: (err) => toast.error(getErrorMessage(err)),
    });

    if (isLoading) return <Spinner size="lg" />;
    if (isError) {
        const notFound = error.response?.status === 404;
        return (
            <div>
                <ErrorMessage message={notFound ? "Member not found." : getErrorMessage(error)} />
                <Link to="/members" className="mt-4 inline-block text-blue-600 hover:underline">
                    Back to list
                </Link>
            </div>
        );
    }

    const canManage = canManagePos(user?.role);

    return (
        <div>
            <Breadcrumbs items={[{ label: "Members", to: "/members" }, { label: member.nameEn }]} />

            <div className="mb-4 flex items-center justify-between gap-4">
                <div className="flex items-center gap-3">
                    <h1 className="text-2xl font-bold">{member.nameEn}</h1>
                    <StatusBadge status={member.status} />
                </div>
                {canManage && (
                    <div className="flex gap-2">
                        <Button
                            variant="secondary"
                            onClick={() => {
                                setNewStatus(member.status);
                                setStatusOpen(true);
                            }}
                        >
                            Change status
                        </Button>
                        <Link to={`/members/${member.id}/edit`}>
                            <Button variant="secondary">Edit</Button>
                        </Link>
                    </div>
                )}
            </div>

            <div role="tablist" className="mb-4 flex gap-4 border-b border-gray-200">
                {TABS.map((t) => (
                    <button
                        key={t.key}
                        type="button"
                        role="tab"
                        aria-selected={tab === t.key}
                        onClick={() => setTab(t.key)}
                        className={`-mb-px border-b-2 px-1 pb-2 text-sm font-medium ${
                            tab === t.key
                                ? "border-slate-800 text-slate-900"
                                : "border-transparent text-gray-500 hover:text-gray-800"
                        }`}
                    >
                        {t.label}
                    </button>
                ))}
            </div>

            {tab === "details" && (
                <dl className="grid gap-4 rounded bg-white p-6 shadow sm:grid-cols-2 lg:grid-cols-3">
                    <Field label="Member no." value={member.memberNo} />
                    <Field label="Branch" value={member.branchName} />
                    <Field label="Name (Bangla)" value={member.nameBn} />
                    <Field label="Father's name" value={member.fatherName} />
                    <Field label="Date of birth" value={formatDate(member.dob)} />
                    <Field label="Gender" value={member.gender} />
                    <Field label="NID" value={member.nid} />
                    <Field label="Phone" value={member.phone} />
                    <Field label="Address" value={member.address} />
                    <Field label="Occupation" value={member.occupation} />
                    <Field label="Monthly income" value={formatMoney(member.monthlyIncome)} />
                    <Field label="Registered" value={formatDate(member.createdAt)} />
                </dl>
            )}

            {tab === "loans" && <MemberLoans memberId={member.id} />}
            {tab === "savings" && (
                <p className="rounded bg-white p-6 text-sm text-gray-600 shadow">Savings will appear here.</p>
            )}

            <Modal
                open={statusOpen}
                onClose={() => setStatusOpen(false)}
                title="Change member status"
                footer={
                    <>
                        <Button variant="secondary" onClick={() => setStatusOpen(false)} disabled={statusMutation.isPending}>
                            Cancel
                        </Button>
                        <Button
                            onClick={() => statusMutation.mutate()}
                            loading={statusMutation.isPending}
                            disabled={newStatus === member.status}
                        >
                            Save
                        </Button>
                    </>
                }
            >
                <Select
                    aria-label="New status"
                    value={newStatus}
                    onChange={(e) => setNewStatus(e.target.value)}
                    options={MEMBER_STATUSES.map((s) => ({ value: s, label: s }))}
                />
            </Modal>
        </div>
    );
}
