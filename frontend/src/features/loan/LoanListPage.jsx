import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { searchLoans } from "@/api/loans";
import { useAuth } from "@/auth/AuthContext";
import { Button, DataTable, ErrorMessage, Input, StatusBadge } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { formatDate, formatMoney } from "@/lib/format";
import { canApplyLoan } from "@/lib/permissions";
import { useDebounce } from "@/lib/useDebounce";
import { usePageParams } from "@/lib/usePageParams";
import { LOAN_STATUSES } from "@/types/loan";

const columns = [
    {
        key: "loanNo",
        header: "Loan no.",
        sortable: true,
        render: (l) => (
            <Link to={`/loans/${l.id}`} className="text-blue-600 hover:underline">
                {l.loanNo}
            </Link>
        ),
    },
    { key: "memberName", header: "Member" },
    { key: "productName", header: "Product" },
    { key: "requestedAmount", header: "Amount", sortable: true, render: (l) => formatMoney(l.approvedAmount ?? l.requestedAmount) },
    { key: "status", header: "Status", sortable: true, render: (l) => <StatusBadge status={l.status} /> },
    { key: "createdAt", header: "Created", sortable: true, render: (l) => formatDate(l.createdAt) },
];

export default function LoanListPage() {
    const { user } = useAuth();
    const { page, size, sort, search, searchParams, setPage, setSize, setSort, setSearch, setFilter } = usePageParams({
        sort: "createdAt,desc",
    });
    const status = searchParams.get("status") ?? "";

    const [text, setText] = useState(search);
    const debounced = useDebounce(text);
    useEffect(() => {
        if (debounced !== search) setSearch(debounced);
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [debounced]);

    const params = { page, size, sort, q: search, status };
    const { data, isLoading, isFetching, isError, error } = useQuery({
        queryKey: ["loans", params],
        queryFn: () => searchLoans(params),
        placeholderData: keepPreviousData,
    });

    const tabs = [{ value: "", label: "All" }, ...LOAN_STATUSES.map((s) => ({ value: s, label: s }))];

    return (
        <div>
            <h1 className="mb-4 text-2xl font-bold">Loans</h1>

            <div role="tablist" aria-label="Loan status" className="mb-4 flex flex-wrap gap-2">
                {tabs.map((t) => (
                    <button
                        key={t.value}
                        type="button"
                        role="tab"
                        aria-selected={status === t.value}
                        onClick={() => setFilter("status", t.value)}
                        className={`rounded-full border px-3 py-1 text-xs font-medium ${
                            status === t.value
                                ? "border-slate-800 bg-slate-800 text-white"
                                : "border-gray-300 bg-white text-gray-700 hover:bg-gray-100"
                        }`}
                    >
                        {t.label}
                    </button>
                ))}
            </div>

            <div className="mb-4 flex items-center justify-between gap-4">
                <div className="w-80">
                    <Input
                        type="search"
                        aria-label="Search loans"
                        placeholder="Search loan no. or member..."
                        value={text}
                        onChange={(e) => setText(e.target.value)}
                    />
                </div>
                {canApplyLoan(user?.role) && (
                    <Link to="/loans/new" className="shrink-0">
                        <Button>New application</Button>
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
                emptyTitle="No loans found"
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
