import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { searchLoans } from "@/api/loans";
import { DataTable, ErrorMessage, StatusBadge } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { formatDate, formatMoney } from "@/lib/format";

const columns = [
    {
        key: "loanNo",
        header: "Loan no.",
        render: (l) => (
            <Link to={`/loans/${l.id}`} className="text-blue-600 hover:underline">
                {l.loanNo}
            </Link>
        ),
    },
    { key: "productName", header: "Product" },
    { key: "amount", header: "Amount", render: (l) => formatMoney(l.approvedAmount ?? l.requestedAmount) },
    { key: "outstandingAmount", header: "Outstanding", render: (l) => (l.outstandingAmount != null ? formatMoney(l.outstandingAmount) : "-") },
    { key: "status", header: "Status", render: (l) => <StatusBadge status={l.status} /> },
    { key: "createdAt", header: "Created", render: (l) => formatDate(l.createdAt) },
];

export default function MemberLoans({ memberId }) {
    const { data, isLoading, isError, error } = useQuery({
        queryKey: ["loans", { memberId }],
        queryFn: () => searchLoans({ memberId, size: 50, sort: "createdAt,desc" }),
    });

    if (isError) return <ErrorMessage message={getErrorMessage(error)} />;
    return <DataTable columns={columns} data={data?.content ?? []} loading={isLoading} emptyTitle="This member has no loans" />;
}
