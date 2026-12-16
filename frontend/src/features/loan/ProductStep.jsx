import { useQuery } from "@tanstack/react-query";
import { searchProducts } from "@/api/products";
import { ErrorMessage, Spinner } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { formatMoney } from "@/lib/format";

export default function ProductStep({ product, onPick }) {
    const { data, isLoading, isError, error } = useQuery({
        queryKey: ["products", "wizard"],
        queryFn: () => searchProducts({ status: "ACTIVE", size: 100, sort: "name,asc" }),
    });

    if (isLoading) return <Spinner size="lg" />;
    if (isError) return <ErrorMessage message={getErrorMessage(error)} />;

    const items = data?.content ?? [];
    if (items.length === 0) return <p className="text-sm text-gray-600">There are no active loan products.</p>;

    return (
        <div role="radiogroup" aria-label="Loan product" className="grid gap-3 sm:grid-cols-2">
            {items.map((p) => {
                const selected = product?.id === p.id;
                return (
                    <button
                        key={p.id}
                        type="button"
                        role="radio"
                        aria-checked={selected}
                        onClick={() => onPick(p)}
                        className={`rounded border p-3 text-left text-sm hover:bg-gray-50 ${
                            selected ? "border-slate-800 ring-2 ring-slate-800" : "border-gray-300"
                        }`}
                    >
                        <div className="font-semibold">{p.name}</div>
                        <div className="text-gray-600">
                            {p.ratePa}% · {p.interestMethod} · {p.frequency}
                        </div>
                        <div className="text-gray-600">
                            {formatMoney(p.minAmount)} to {formatMoney(p.maxAmount)}
                        </div>
                        <div className="text-gray-600">Tenures: {(p.allowedTenures ?? []).join(", ")}</div>
                    </button>
                );
            })}
        </div>
    );
}
