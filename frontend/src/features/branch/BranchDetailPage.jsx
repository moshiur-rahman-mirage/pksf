import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { getBranch } from "@/api/branches";
import { useAuth } from "@/auth/AuthContext";
import { Breadcrumbs, Button, ErrorMessage, Spinner, StatusBadge } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { canManagePos } from "@/lib/permissions";
import { formatDate } from "@/lib/format";
import BranchFormModal from "./BranchFormModal";
import OfficersSection from "../officer/OfficersSection";

export default function BranchDetailPage() {
    const { id } = useParams();
    const { user } = useAuth();
    const [editOpen, setEditOpen] = useState(false);

    const { data: branch, isLoading, isError, error } = useQuery({
        queryKey: ["branch", id],
        queryFn: () => getBranch(id),
    });

    if (isLoading) return <Spinner size="lg" />;

    if (isError) {
        const notFound = error.response?.status === 404;
        return (
            <div>
                <ErrorMessage message={notFound ? "Branch not found." : getErrorMessage(error)} />
                <Link to="/pos" className="mt-4 inline-block text-blue-600 hover:underline">
                    Back to list
                </Link>
            </div>
        );
    }

    return (
        <div>
            <Breadcrumbs
                items={[
                    { label: "Partner Organizations", to: "/pos" },
                    { label: branch.poName, to: `/pos/${branch.poId}` },
                    { label: branch.name },
                ]}
            />
            <div className="mb-4 flex items-center justify-between gap-4">
                <div className="flex items-center gap-3">
                    <h1 className="text-2xl font-bold">{branch.name}</h1>
                    <StatusBadge status={branch.status} />
                </div>
                {canManagePos(user?.role) && (
                    <Button variant="secondary" onClick={() => setEditOpen(true)}>
                        Edit
                    </Button>
                )}
            </div>

            <dl className="mb-8 grid gap-4 rounded bg-white p-6 shadow sm:grid-cols-2 lg:grid-cols-3">
                <div>
                    <dt className="text-xs uppercase text-gray-500">Code</dt>
                    <dd className="text-sm">{branch.code}</dd>
                </div>
                <div>
                    <dt className="text-xs uppercase text-gray-500">Partner organization</dt>
                    <dd className="text-sm">
                        <Link to={`/pos/${branch.poId}`} className="text-blue-600 hover:underline">
                            {branch.poName}
                        </Link>
                    </dd>
                </div>
                <div>
                    <dt className="text-xs uppercase text-gray-500">Opened on</dt>
                    <dd className="text-sm">{formatDate(branch.openedOn)}</dd>
                </div>
                <div className="sm:col-span-2 lg:col-span-3">
                    <dt className="text-xs uppercase text-gray-500">Address</dt>
                    <dd className="text-sm">{branch.address || "-"}</dd>
                </div>
            </dl>

            <OfficersSection branch={branch} />

            <BranchFormModal
                open={editOpen}
                poId={branch.poId}
                branch={branch}
                onClose={() => setEditOpen(false)}
            />
        </div>
    );
}