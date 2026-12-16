import Spinner from "./Spinner";
import EmptyState from "./EmptyState";
import Button from "./Button";

// columns: [{ key, header, sortable?, render?(row), className? }]
export default function DataTable({
    columns,
    data = [],
    rowKey = "id",
    loading = false,
    emptyTitle = "No results",
    emptyDescription,
    sort = "",
    onSort,
    pagination,
}) {
    const [sortField, sortDir] = sort.split(",");

    const nextSort = (key) => {
        if (sortField !== key) return `${key},asc`;
        if (sortDir === "asc") return `${key},desc`;
        return "";
    };

    const ariaSort = (col) =>
        col.sortable && sortField === col.key
            ? sortDir === "desc"
                ? "descending"
                : "ascending"
            : col.sortable
              ? "none"
              : undefined;

    return (
        <div>
            <div className="relative overflow-x-auto rounded border border-gray-200 bg-white">
                <table className="w-full text-left text-sm">
                    <thead className="bg-gray-50 text-xs uppercase text-gray-600">
                        <tr>
                            {columns.map((col) => (
                                <th key={col.key} scope="col" aria-sort={ariaSort(col)} className="px-4 py-3">
                                    {col.sortable && onSort ? (
                                        <button
                                            type="button"
                                            onClick={() => onSort(nextSort(col.key))}
                                            className="inline-flex items-center gap-1 font-semibold uppercase hover:text-black"
                                        >
                                            {col.header}
                                            <span aria-hidden="true">
                                                {sortField === col.key ? (sortDir === "desc" ? "▼" : "▲") : "↕"}
                                            </span>
                                        </button>
                                    ) : (
                                        col.header
                                    )}
                                </th>
                            ))}
                        </tr>
                    </thead>
                    <tbody>
                        {data.map((row) => (
                            <tr key={row[rowKey]} className="border-t border-gray-100 hover:bg-gray-50">
                                {columns.map((col) => (
                                    <td key={col.key} className={`px-4 py-3 ${col.className ?? ""}`}>
                                        {col.render ? col.render(row) : row[col.key]}
                                    </td>
                                ))}
                            </tr>
                        ))}
                    </tbody>
                </table>

                {!loading && data.length === 0 && (
                    <div className="p-4">
                        <EmptyState title={emptyTitle} description={emptyDescription} />
                    </div>
                )}

                {loading && (
                    <div className="absolute inset-0 flex items-center justify-center bg-white/60">
                        <Spinner size="lg" />
                    </div>
                )}
            </div>

            {pagination && <PaginationBar {...pagination} />}
        </div>
    );
}

function PaginationBar({ page, size, totalElements, onPageChange, onSizeChange, sizeOptions = [10, 20, 50] }) {
    const totalPages = Math.max(1, Math.ceil(totalElements / size));
    const from = totalElements === 0 ? 0 : page * size + 1;
    const to = Math.min((page + 1) * size, totalElements);

    return (
        <div className="mt-3 flex flex-wrap items-center justify-between gap-3 text-sm">
            <span>
                {from}–{to} of {totalElements}
            </span>

            <div className="flex items-center gap-2">
                {onSizeChange && (
                    <select
                        aria-label="Rows per page"
                        value={size}
                        onChange={(e) => onSizeChange(Number(e.target.value))}
                        className="rounded border border-gray-300 bg-white p-1.5"
                    >
                        {sizeOptions.map((n) => (
                            <option key={n} value={n}>
                                {n} / page
                            </option>
                        ))}
                    </select>
                )}
                <Button size="sm" variant="secondary" disabled={page <= 0} onClick={() => onPageChange(page - 1)}>
                    Prev
                </Button>
                <span>
                    Page {page + 1} of {totalPages}
                </span>
                <Button
                    size="sm"
                    variant="secondary"
                    disabled={page + 1 >= totalPages}
                    onClick={() => onPageChange(page + 1)}
                >
                    Next
                </Button>
            </div>
        </div>
    );
}
