import { useState } from "react";
import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { changeOfficerStatus, listOfficers } from "@/api/officers";
import { useAuth } from "@/auth/AuthContext";
import { Button, ConfirmDialog, DataTable, ErrorMessage, StatusBadge } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { formatDate } from "@/lib/format";
import { canManagePos } from "@/lib/permissions";
import { toast } from "@/lib/toast";
import OfficerFormModal from "./OfficerFormModal";

export default function OfficersSection({ branch }) {
    const { user } = useAuth();
    const canManage = canManagePos(user?.role);
    const queryClient = useQueryClient();

    const [page, setPage] = useState(0);
    const [size, setSize] = useState(10);
    const [sort, setSort] = useState("");

    const [editing, setEditing] = useState(null); // null | "new" | officer
    const [statusTarget, setStatusTarget] = useState(null);
    const nextStatus = statusTarget?.status === "ACTIVE" ? "INACTIVE" : "ACTIVE";

    const params = { page, size, sort };

    const { data, isLoading, isFetching, isError, error } = useQuery({
        queryKey: ["officers", branch.id, params],
        queryFn: () => listOfficers(branch.id, params),
        placeholderData: keepPreviousData,
    });

    const statusMutation = useMutation({
        mutationFn: () => changeOfficerStatus(statusTarget.id, nextStatus),
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ["officers"] });
            toast.success(`${statusTarget.fullName} is now ${nextStatus.toLowerCase()}`);
            setStatusTarget(null);
        },
        onError: (err) => {
            toast.error(getErrorMessage(err));
            setStatusTarget(null);
        },
    });

    const baseColumns = [
        { key: "employeeCode", header: "Code", sortable: true },
        { key: "fullName", header: "Name", sortable: true },
        { key: "username", header: "Username" },
        { key: "phone", header: "Phone", render: (o) => o.phone || "-" },
        { key: "joinedOn", header: "Joined", sortable: true, render: (o) => formatDate(o.joinedOn) },
        { key: "status", header: "Status", sortable: true, render: (o) => <StatusBadge status={o.status} /> },
    ];

    const columns = canManage
        ? [
              ...baseColumns,
              {
                  key: "actions",
                  header: "",
                  render: (o) => (
                      <div className="flex gap-3">
                          <button type="button" onClick={() => setEditing(o)} className="text-blue-600 hover:underline">
                              Edit
                          </button>
                          <button
                              type="button"
                              onClick={() => setStatusTarget(o)}
                              className="text-blue-600 hover:underline"
                          >
                              {o.status === "ACTIVE" ? "Deactivate" : "Activate"}
                          </button>
                      </div>
                  ),
              },
          ]
        : baseColumns;

    return (
        <section>
            <div className="mb-4 flex items-center justify-between">
                <h2 className="text-lg font-semibold">Field officers</h2>
                {canManage && (
                    <Button onClick={() => setEditing("new")} disabled={branch.status !== "ACTIVE"}>
                        New officer
                    </Button>
                )}
            </div>

            {isError && <ErrorMessage message={getErrorMessage(error)} className="mb-4" />}

            <DataTable
                columns={columns}
                data={data?.content ?? []}
                loading={isLoading || isFetching}
                sort={sort}
                onSort={(s) => {
                    setSort(s);
                    setPage(0);
                }}
                emptyTitle="No field officers in this branch"
                pagination={{
                    page,
                    size,
                    totalElements: data?.totalElements ?? 0,
                    onPageChange: setPage,
                    onSizeChange: (n) => {
                        setSize(n);
                        setPage(0);
                    },
                }}
            />

            <OfficerFormModal
                open={editing !== null}
                branchId={branch.id}
                officer={editing && editing !== "new" ? editing : null}
                onClose={() => setEditing(null)}
            />

            <ConfirmDialog
                open={statusTarget !== null}
                title={`${nextStatus === "INACTIVE" ? "Deactivate" : "Activate"} this officer?`}
                message={
                    statusTarget && `${statusTarget.fullName} (${statusTarget.employeeCode}) will be set to ${nextStatus}.`
                }
                confirmLabel={nextStatus === "INACTIVE" ? "Deactivate" : "Activate"}
                variant={nextStatus === "INACTIVE" ? "danger" : "primary"}
                loading={statusMutation.isPending}
                onConfirm={() => statusMutation.mutate()}
                onCancel={() => setStatusTarget(null)}
            />
        </section>
    );
}
