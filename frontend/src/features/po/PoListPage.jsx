import { useState } from "react";
import { Link } from "react-router-dom";
import { useMutation, useQuery, useQueryClient, keepPreviousData } from "@tanstack/react-query";
import { changePoStatus, searchPos } from "@/api/pos";
import { useAuth } from "@/auth/AuthContext";
import { Button, ConfirmDialog, DataTable, StatusBadge, ErrorMessage } from "@/components/ui";
import { usePageParams } from "@/lib/usePageParams";
import { getErrorMessage } from "@/lib/apiError";
import { canManagePos } from "@/lib/permissions";
import { toast } from "@/lib/toast";
import { formatDate } from "@/lib/format";
import PoFilters from "./PoFilters";

// column keys are the backend's sortable field names
const columns = [
    { key: "code", header: "Code", sortable: true },
    { key: "name", header: "Name", sortable: true,
        render: (po)=>(
            <Link to={`/pos/${po.id}`} className="text-blue-600 hover:underline">
                {po.name}
            </Link>

        )
     },
    { key: "type", header: "Type", sortable: true },
    { key: "district", header: "District", sortable: true },
    { key: "status", header: "Status", sortable: true, render: (po) => <StatusBadge status={po.status} /> },
    { key: "joinedOn", header: "Joined", sortable: true, render: (po) => formatDate(po.joinedOn) },
];

export default function PoListPage() {
    const { user } = useAuth();
    const { page, size, sort, search, searchParams, setPage, setSize, setSort, setSearch, setFilter, setFilters } =
        usePageParams();

    const status = searchParams.get("status") ?? "";
    const isAdmin = canManagePos(user?.role);
    const queryClient = useQueryClient();

    // the PO whose status we are about to flip (null = dialog closed)
    const [statusTarget, setStatusTarget] = useState(null);
    const nextStatus = statusTarget?.status === "ACTIVE" ? "INACTIVE" : "ACTIVE";

    const statusMutation = useMutation({
        mutationFn: () => changePoStatus(statusTarget.id, nextStatus),
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ["pos"] }); // list refetches, badge flips
            toast.success(`${statusTarget.name} is now ${nextStatus.toLowerCase()}`);
            setStatusTarget(null);
        },
        onError: (err) => {
            toast.error(getErrorMessage(err));
            setStatusTarget(null);
        },
    });

    // Edit and status actions exist only for roles the backend lets manage POs
    const tableColumns = isAdmin
        ? [
              ...columns,
              {
                  key: "actions",
                  header: "",
                  render: (po) => (
                      <div className="flex gap-3">
                          <Link to={`/pos/${po.id}/edit`} className="text-blue-600 hover:underline">
                              Edit
                          </Link>
                          <button
                              type="button"
                              onClick={() => setStatusTarget(po)}
                              className="text-blue-600 hover:underline"
                          >
                              {po.status === "ACTIVE" ? "Deactivate" : "Activate"}
                          </button>
                      </div>
                  ),
              },
          ]
        : columns;

    // the backend calls the search parameter `q`
    const params = { page, size, sort, q: search, status };

    const { data, isLoading, isFetching, isError, error } = useQuery({
        queryKey: ["pos", params],
        queryFn: () => searchPos(params),
        placeholderData: keepPreviousData, // keep old rows on screen while the next page loads
    });

    return (
        <div>
            <div className="mb-4">
                <h1 className="text-2xl font-bold">
                    Partner Organizations
                </h1>
            </div>

            <div className="mb-4 flex items-center justify-between gap-4">
                <PoFilters
                    search={search}
                    status={status}
                    setSearch={setSearch}
                    setFilter={setFilter}
                    clearAll={() => setFilters({ search: "", status: "" })}
                />

                {isAdmin && (
                    <Link to="/pos/new" className="shrink-0">
                        <Button>New PO</Button>
                    </Link>
                )}
            </div>

            {isError && <ErrorMessage message={getErrorMessage(error)} className="mb-4" />}

            <DataTable
                columns={tableColumns}
                data={data?.content ?? []}
                loading={isLoading || isFetching}
                sort={sort}
                onSort={setSort}
                emptyTitle="No partner organizations found"
                pagination={{
                    page,
                    size,
                    totalElements: data?.totalElements ?? 0,
                    onPageChange: setPage,
                    onSizeChange: setSize,
                }}
            />

            <ConfirmDialog
                open={statusTarget !== null}
                title={`${nextStatus === "INACTIVE" ? "Deactivate" : "Activate"} this PO?`}
                message={
                    statusTarget &&
                    `${statusTarget.name} (${statusTarget.code}) will be set to ${nextStatus}.`
                }
                confirmLabel={nextStatus === "INACTIVE" ? "Deactivate" : "Activate"}
                variant={nextStatus === "INACTIVE" ? "danger" : "primary"}
                loading={statusMutation.isPending}
                onConfirm={() => statusMutation.mutate()}
                onCancel={() => setStatusTarget(null)}
            />
        </div>
    );
}
