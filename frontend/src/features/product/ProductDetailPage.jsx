import { Link, useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { getProduct } from "@/api/products";
import { useAuth } from "@/auth/AuthContext";
import { Breadcrumbs, Button, ErrorMessage, Spinner, StatusBadge } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { formatMoney } from "@/lib/format";
import { canManagePos } from "@/lib/permissions";
import PreviewPanel from "./PreviewPanel";

function Field({ label, value }) {
    return (
        <div>
            <dt className="text-xs uppercase text-gray-500">{label}</dt>
            <dd className="text-sm">{value ?? "-"}</dd>
        </div>
    );
}

export default function ProductDetailPage() {
    const { id } = useParams();
    const { user } = useAuth();

    const { data: p, isLoading, isError, error } = useQuery({
        queryKey: ["product", id],
        queryFn: () => getProduct(id),
    });

    if (isLoading) return <Spinner size="lg" />;
    if (isError) {
        const notFound = error.response?.status === 404;
        return (
            <div>
                <ErrorMessage message={notFound ? "Loan product not found." : getErrorMessage(error)} />
                <Link to="/products" className="mt-4 inline-block text-blue-600 hover:underline">
                    Back to list
                </Link>
            </div>
        );
    }

    return (
        <div className="space-y-6">
            <div>
                <Breadcrumbs items={[{ label: "Loan Products", to: "/products" }, { label: p.name }]} />
                <div className="flex items-center justify-between gap-4">
                    <div className="flex items-center gap-3">
                        <h1 className="text-2xl font-bold">{p.name}</h1>
                        <StatusBadge status={p.status} />
                    </div>
                    {canManagePos(user?.role) && (
                        <Link to={`/products/${p.id}/edit`}>
                            <Button variant="secondary">Edit</Button>
                        </Link>
                    )}
                </div>
            </div>

            <dl className="grid gap-4 rounded bg-white p-6 shadow sm:grid-cols-2 lg:grid-cols-4">
                <Field label="Code" value={p.code} />
                <Field label="Rate (per year)" value={`${p.ratePa}%`} />
                <Field label="Method" value={p.interestMethod} />
                <Field label="Frequency" value={p.frequency} />
                <Field label="Min amount" value={formatMoney(p.minAmount)} />
                <Field label="Max amount" value={formatMoney(p.maxAmount)} />
                <Field label="Tenures" value={(p.allowedTenures ?? []).join(", ")} />
                <Field label="Grace days" value={p.graceDays} />
                <Field label="Processing fee" value={p.processingFeePct != null ? `${p.processingFeePct}%` : "-"} />
                <Field label="Late fee" value={p.lateFeePct != null ? `${p.lateFeePct}%` : "-"} />
                <Field label="Age" value={p.minAge != null || p.maxAge != null ? `${p.minAge ?? "-"} to ${p.maxAge ?? "-"}` : "-"} />
                <Field label="Eligible gender" value={p.eligibleGender ?? "Any"} />
            </dl>

            <PreviewPanel key={p.id} product={p} />
        </div>
    );
}
