import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { changeProductStatus, searchProducts } from "@/api/products";
import { useAuth } from "@/auth/AuthContext";
import { Button, ConfirmDialog, DataTable, ErrorMessage, Input, Select, StatusBadge } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { formatMoney } from "@/lib/format";
import { canManagePos } from "@/lib/permissions";
import { toast } from "@/lib/toast";
import { useDebounce } from "@/lib/useDebounce";
import { usePageParams } from "@/lib/usePageParams";
import { INTEREST_METHODS, PRODUCT_STATUSES } from "@/types/product";

export default function ProductListPage() {
    const { user } = useAuth();
    const isAdmin = canManagePos(user?.role);
    const queryClient = useQueryClient();
    const { page, size, sort, search, searchParams, setPage, setSize, setSort, setSearch, setFilter, setFilters } =
        usePageParams();
    const status = searchParams.get("status") ?? "";
    const method = searchParams.get("method") ?? "";

    const [text, setText] = useState(search);
    const debounced = useDebounce(text);
    useEffect(() => {
        if (debounced !== search) setSearch(debounced);
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [debounced]);

    const [target, setTarget] = useState(null);
    const nextStatus = target?.status === "ACTIVE" ? "RETIRED" : "ACTIVE";

    const statusMutation = useMutation({
        mutationFn: () => changeProductStatus(target.id, nextStatus),
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ["products"] });
            toast.success(`${target.name} is now ${nextStatus.toLowerCase()}`);
            setTarget(null);
        },
        onError: (err) => {
            toast.error(getErrorMessage(err));
            setTarget(null);
        },
    });

    const params = { page, size, sort, name: search, status, method };
    const { data, isLoading, isFetching, isError, error } = useQuery({
        queryKey: ["products", params],
        queryFn: () => searchProducts(params),
        placeholderData: keepPreviousData,
    });

    const baseColumns = [
        { key: "code", header: "Code", sortable: true },
        {
            key: "name",
            header: "Name",
            sortable: true,
            render: (p) => (
                <Link to={`/products/${p.id}`} className="text-blue-600 hover:underline">
                    {p.name}
                </Link>
            ),
        },
        { key: "ratePa", header: "Rate", sortable: true, render: (p) => `${p.ratePa}%` },
        { key: "interestMethod", header: "Method", sortable: true },
        { key: "frequency", header: "Frequency", sortable: true },
        { key: "minAmount", header: "Min", sortable: true, render: (p) => formatMoney(p.minAmount) },
        { key: "maxAmount", header: "Max", sortable: true, render: (p) => formatMoney(p.maxAmount) },
        { key: "status", header: "Status", sortable: true, render: (p) => <StatusBadge status={p.status} /> },
    ];

    const columns = isAdmin
        ? [
              ...baseColumns,
              {
                  key: "actions",
                  header: "",
                  render: (p) => (
                      <div className="flex gap-3">
                          <Link to={`/products/${p.id}/edit`} className="text-blue-600 hover:underline">
                              Edit
                          </Link>
                          <button type="button" onClick={() => setTarget(p)} className="text-blue-600 hover:underline">
                              {p.status === "ACTIVE" ? "Retire" : "Reactivate"}
                          </button>
                      </div>
                  ),
              },
          ]
        : baseColumns;

    return (
        <div>
            <h1 className="mb-4 text-2xl font-bold">Loan Products</h1>

            <div className="mb-4 flex items-center justify-between gap-4">
                <div className="flex flex-1 flex-wrap items-center gap-3">
                    <div className="w-64">
                        <Input
                            type="search"
                            aria-label="Search products by name"
                            placeholder="Search name..."
                            value={text}
                            onChange={(e) => setText(e.target.value)}
                        />
                    </div>
                    <div className="w-40">
                        <Select
                            aria-label="Status"
                            placeholder="All statuses"
                            value={status}
                            onChange={(e) => setFilter("status", e.target.value)}
                            options={PRODUCT_STATUSES.map((s) => ({ value: s, label: s }))}
                        />
                    </div>
                    <div className="w-40">
                        <Select
                            aria-label="Method"
                            placeholder="All methods"
                            value={method}
                            onChange={(e) => setFilter("method", e.target.value)}
                            options={INTEREST_METHODS.map((s) => ({ value: s, label: s }))}
                        />
                    </div>
                    {(text || status || method) && (
                        <Button
                            variant="ghost"
                            onClick={() => {
                                setText("");
                                setFilters({ search: "", status: "", method: "" });
                            }}
                        >
                            Clear filters
                        </Button>
                    )}
                </div>
                {isAdmin && (
                    <Link to="/products/new" className="shrink-0">
                        <Button>New product</Button>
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
                emptyTitle="No loan products found"
                pagination={{
                    page,
                    size,
                    totalElements: data?.totalElements ?? 0,
                    onPageChange: setPage,
                    onSizeChange: setSize,
                }}
            />

            <ConfirmDialog
                open={target !== null}
                title={`${nextStatus === "RETIRED" ? "Retire" : "Reactivate"} this product?`}
                message={target && `${target.name} (${target.code}) will be set to ${nextStatus}.`}
                confirmLabel={nextStatus === "RETIRED" ? "Retire" : "Reactivate"}
                variant={nextStatus === "RETIRED" ? "danger" : "primary"}
                loading={statusMutation.isPending}
                onConfirm={() => statusMutation.mutate()}
                onCancel={() => setTarget(null)}
            />
        </div>
    );
}
