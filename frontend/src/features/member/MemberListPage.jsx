import { Link } from "react-router-dom";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { searchMembers } from "@/api/members";
import { useAuth } from "@/auth/AuthContext";
import { Button, DataTable, ErrorMessage, StatusBadge } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { maskNid } from "@/lib/nid";
import { canManagePos } from "@/lib/permissions";
import { usePageParams } from "@/lib/usePageParams";
import MemberFilters from "./MemberFilters";

const columns = [
    { key: "memberNo", header: "Member no." },
    {
        key: "nameEn",
        header: "Name",
        sortable: true,
        render: (m) => (
            <Link to={`/members/${m.id}`} className="text-blue-600 hover:underline">
                {m.nameEn}
            </Link>
        ),
    },
    { key: "nid", header: "NID", render: (m) => maskNid(m.nid) },
    { key: "phone", header: "Phone" },
    { key: "branchName", header: "Branch" },
    { key: "status", header: "Status", sortable: true, render: (m) => <StatusBadge status={m.status} /> },
];

export default function MemberListPage() {
    const { user } = useAuth();
    const { page, size, sort, search, searchParams, setPage, setSize, setSort, setSearch, setFilter, setFilters } =
        usePageParams();
    const status = searchParams.get("status") ?? "";

    const params = { page, size, sort, q: search, status };

    const { data, isLoading, isFetching, isError, error } = useQuery({
        queryKey: ["members", params],
        queryFn: () => searchMembers(params),
        placeholderData: keepPreviousData,
    });

    return (
        <div>
            <h1 className="mb-4 text-2xl font-bold">Members</h1>

            <div className="mb-4 flex items-center justify-between gap-4">
                <MemberFilters
                    search={search}
                    status={status}
                    setSearch={setSearch}
                    setFilter={setFilter}
                    clearAll={() => setFilters({ search: "", status: "" })}
                />
                {canManagePos(user?.role) && (
                    <Link to="/members/new" className="shrink-0">
                        <Button>New member</Button>
                    </Link>
                )}
            </div>

            {isError && <ErrorMessage message={getErrorMessage(error)} className="mb-4" />}

            <DataTable
                columns={columns}
                data={data?.content ?? []}
                loading={isLoading || isFetching}
                sort={sort}
                onSort={setSort}
                emptyTitle="No members found"
                pagination={{
                    page,
                    size,
                    totalElements: data?.totalElements ?? 0,
                    onPageChange: setPage,
                    onSizeChange: setSize,
                }}
            />
        </div>
    );
}
