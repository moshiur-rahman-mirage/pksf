import { useState } from "react";
import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { disableUser, listUsers } from "@/api/users";
import { Badge, Button, ConfirmDialog, DataTable, ErrorMessage } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { toast } from "@/lib/toast";
import { usePageParams } from "@/lib/usePageParams";
import PasswordModal from "./PasswordModal";
import UserFormModal from "./UserFormModal";

export default function UserListPage() {
    const queryClient = useQueryClient();
    const { page, size, sort, setPage, setSize, setSort } = usePageParams();

    const [editing, setEditing] = useState(null); // null | "new" | user
    const [passwordFor, setPasswordFor] = useState(null);
    const [disableTarget, setDisableTarget] = useState(null);

    const params = { page, size, sort };
    const { data, isLoading, isFetching, isError, error } = useQuery({
        queryKey: ["users", params],
        queryFn: () => listUsers(params),
        placeholderData: keepPreviousData,
    });

    const disableMutation = useMutation({
        mutationFn: () => disableUser(disableTarget.id),
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ["users"] });
            toast.success(`${disableTarget.username} was disabled`);
            setDisableTarget(null);
        },
        onError: (err) => {
            toast.error(getErrorMessage(err));
            setDisableTarget(null);
        },
    });

    const columns = [
        { key: "username", header: "Username", sortable: true },
        { key: "email", header: "Email", sortable: true },
        { key: "role", header: "Role", sortable: true },
        {
            key: "enabled",
            header: "Account",
            render: (u) => <Badge color={u.enabled ? "green" : "gray"}>{u.enabled ? "ENABLED" : "DISABLED"}</Badge>,
        },
        {
            key: "actions",
            header: "",
            render: (u) => (
                <div className="flex gap-3">
                    <button type="button" onClick={() => setEditing(u)} className="text-blue-600 hover:underline">
                        Edit
                    </button>
                    <button type="button" onClick={() => setPasswordFor(u)} className="text-blue-600 hover:underline">
                        Password
                    </button>
                    {u.enabled && (
                        <button type="button" onClick={() => setDisableTarget(u)} className="text-red-600 hover:underline">
                            Disable
                        </button>
                    )}
                </div>
            ),
        },
    ];

    return (
        <div>
            <div className="mb-4 flex items-center justify-between">
                <h1 className="text-2xl font-bold">Users</h1>
                <Button onClick={() => setEditing("new")}>New user</Button>
            </div>

            {isError && <ErrorMessage message={getErrorMessage(error)} className="mb-4" />}

            <DataTable
                columns={columns}
                data={data?.content ?? []}
                loading={isLoading || isFetching}
                sort={sort}
                onSort={setSort}
                emptyTitle="No users"
                pagination={{
                    page,
                    size,
                    totalElements: data?.totalElements ?? 0,
                    onPageChange: setPage,
                    onSizeChange: setSize,
                }}
            />

            <UserFormModal open={editing !== null} user={editing && editing !== "new" ? editing : null} onClose={() => setEditing(null)} />
            <PasswordModal open={passwordFor !== null} user={passwordFor} onClose={() => setPasswordFor(null)} />

            <ConfirmDialog
                open={disableTarget !== null}
                title="Disable this user?"
                message={disableTarget && `${disableTarget.username} will no longer be able to log in. You can enable the account again from Edit.`}
                confirmLabel="Disable"
                loading={disableMutation.isPending}
                onConfirm={() => disableMutation.mutate()}
                onCancel={() => setDisableTarget(null)}
            />
        </div>
    );
}
