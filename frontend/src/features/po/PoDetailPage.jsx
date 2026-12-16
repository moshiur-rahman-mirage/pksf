import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { getPo } from "@/api/pos";
import { useAuth } from "@/auth/AuthContext";
import { Breadcrumbs, Button, ErrorMessage, Spinner, StatusBadge } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { canManagePos } from "@/lib/permissions";
import { formatDate, formatMoney } from "@/lib/format";
import BranchesTab from "@/features/branch/BranchesTab";

function Field({ label, value }) {
    return (
        <div>
            <dt className="text-xs uppercase text-gray-500">{label}</dt>
            <dd className="text-sm">{value || "-"}</dd>
        </div>
    );
}
export default function PoDetailPage(){
    const { id } = useParams();
    const { user } = useAuth();
    const [tab, setTab] = useState("details");

    const { data: po, isLoading, isError, error } = useQuery({
        queryKey: ["po", id],
        queryFn: () => getPo(id),
    });

    if (isLoading) return <Spinner size="lg" />;

    if (isError) {
        const notFound = error.response?.status === 404;
        return (
            <div>
                <ErrorMessage message={notFound ? "Partner organization not found." : getErrorMessage(error)} />
                <Link to="/pos" className="mt-4 inline-block text-blue-600 hover:underline">
                    Back to list
                </Link>
            </div>
        );
    }

    const tabs = [
        { key: "details", label: "Details" },
        { key: "branches", label: "Branches" },
    ];

    return (
        <div>
            <Breadcrumbs items={[{ label: "Partner Organizations", to: "/pos" }, { label: po.name }]} />
            <div className="mb-4 flex items-center justify-between gap-4">
                <div className="flex items-center gap-3">
                    <h1 className="text-2xl font-bold">{po.name}</h1>
                    <StatusBadge status={po.status} />
                </div>
                {canManagePos(user?.role) && (
                    <Link to={`/pos/${po.id}/edit`}>
                        <Button variant="secondary">Edit</Button>
                    </Link>
                )}
            </div>
            <div role="tablist" className="mb-4 flex gap-4 border-b border-gray-200">
                {tabs.map((t) => (
                    <button
                        key={t.key}
                        type="button"
                        role="tab"
                        aria-selected={tab === t.key}
                        onClick={() => setTab(t.key)}
                        className={`-mb-px border-b-2 px-1 pb-2 text-sm font-medium ${tab === t.key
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
                    <Field label="Code" value={po.code} />
                    <Field label="Type" value={po.type} />
                    <Field label="Registration no." value={po.registrationNo} />
                    <Field label="Division" value={po.division} />
                    <Field label="District" value={po.district} />
                    <Field label="Upazila" value={po.upazila} />
                    <Field label="Address" value={po.address} />
                    <Field label="Contact name" value={po.contactName} />
                    <Field label="Phone" value={po.phone} />
                    <Field label="Email" value={po.email} />
                    <Field label="Website" value={po.website} />
                    <Field label="Joined on" value={formatDate(po.joinedOn)} />
                    <Field label="Credit limit" value={formatMoney(po.creditLimit)} />
                </dl>
            )}
            {tab === "branches" && <BranchesTab po={po} />}
        </div>
    )
}