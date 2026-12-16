import { useState } from "react";
import { useAuth } from "@/auth/AuthContext";
import { Button } from "@/components/ui";
import { canManagePos } from "@/lib/permissions";
import BranchFormModal from "./BranchFormModal";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { DataTable, ErrorMessage, StatusBadge } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { formatDate } from "@/lib/format";
import { listBranches } from "@/api/branches";
import { Link } from "react-router-dom";

export default function BranchesTab({po}){
    const [page,setPage]=useState(0)
    const [size,setSize] = useState(10)
    const [sort,setSort] = useState("")
    const params = {page,size,sort}
    const { user } = useAuth();
    const canManage = canManagePos(user?.role);
    const [editing, setEditing] = useState(null);

    const {data,isLoading,isFetching,isError,error}=useQuery({
        queryKey: ["branches", po.id, params],
        queryFn: () => listBranches(po.id, params),
        placeholderData: keepPreviousData,
    })

    const baseColumns = [
        {key:"code",header:"Code",sortable:true},
        {
            key: "name",
            header: "Name",
            sortable: true,
            render: (b) => (
                <Link to={`/branches/${b.id}`} className="text-blue-600 hover:underline">
                    {b.name}
                </Link>
            ),
        },
        { key: "address", header: "Address" },
        { key: "openedOn", header: "Opened", sortable: true, render: (b) => formatDate(b.openedOn) },
        { key: "status", header: "Status", sortable: true, render: (b) => <StatusBadge status={b.status} /> },
    ]

    const columns = canManage
        ? [
            ...baseColumns,
            {
                key: "actions",
                header: "",
                render: (b) => (
                    <button type="button" onClick={() => setEditing(b)} className="text-blue-600 hover:underline">
                        Edit
                    </button>
                ),
            },
        ]
        : baseColumns;

    return(
        <div>
            {isError && <ErrorMessage message={getErrorMessage(error)} className="mb-4" />}
            {canManage && (
                <div className="mb-4 flex justify-end">
                    <Button onClick={() => setEditing("new")} disabled={po.status !== "ACTIVE"}>
                        New branch
                    </Button>
                </div>
            )}
            <DataTable
                columns={columns}
                data={data?.content ?? []}
                loading={isLoading || isFetching}
                sort={sort}
                onSort={(s) => {
                    setSort(s);
                    setPage(0);
                }}
                emptyTitle="No branches yet"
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
            <BranchFormModal
                open={editing !== null}
                poId={po.id}
                branch={editing && editing !== "new" ? editing : null}
                onClose={() => setEditing(null)}
            />
        </div>
    )
}