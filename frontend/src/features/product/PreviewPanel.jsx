import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { searchProducts } from "@/api/products";
import { ErrorMessage, FormField, Input, Select, Spinner } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import ScheduleTable from "./ScheduleTable";
import { usePreview } from "./usePreview";

function PreviewResult({ productId, inputs }) {
    const { data, isFetching, isError, error, valid } = usePreview(productId, inputs);

    if (!valid) return <p className="text-sm text-gray-500">Enter an amount and choose a tenure.</p>;
    return (
        <div className="relative">
            {isError && <ErrorMessage message={getErrorMessage(error)} />}
            {data && !isError && <ScheduleTable preview={data} />}
            {isFetching && (
                <div className="absolute right-2 top-2">
                    <Spinner size="sm" />
                </div>
            )}
        </div>
    );
}

// F7.4/F7.5 live preview, F7.6 compare with a second product.
export default function PreviewPanel({ product }) {
    const [amount, setAmount] = useState("");
    const [tenure, setTenure] = useState(String(product.allowedTenures?.[0] ?? ""));
    const [startDate, setStartDate] = useState("");
    const [compareId, setCompareId] = useState("");

    const { data: others } = useQuery({
        queryKey: ["products", "compare-list"],
        queryFn: () => searchProducts({ status: "ACTIVE", size: 100, sort: "name,asc" }),
    });

    const inputs = { amount, tenure, startDate };
    const compare = (others?.content ?? []).find((p) => String(p.id) === compareId);

    return (
        <section className="rounded bg-white p-6 shadow">
            <h2 className="mb-4 text-lg font-semibold">Schedule preview</h2>

            <div className="mb-4 grid gap-4 sm:grid-cols-4">
                <FormField label="Amount (৳)" hint={`${product.minAmount} to ${product.maxAmount}`}>
                    <Input inputMode="decimal" value={amount} onChange={(e) => setAmount(e.target.value)} />
                </FormField>
                <FormField label="Tenure (installments)">
                    <Select
                        value={tenure}
                        onChange={(e) => setTenure(e.target.value)}
                        options={(product.allowedTenures ?? []).map((t) => ({ value: t, label: String(t) }))}
                    />
                </FormField>
                <FormField label="Start date" hint="Default: today">
                    <Input type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} />
                </FormField>
                <FormField label="Compare with">
                    <Select
                        placeholder="None"
                        value={compareId}
                        onChange={(e) => setCompareId(e.target.value)}
                        options={(others?.content ?? [])
                            .filter((p) => p.id !== product.id)
                            .map((p) => ({ value: p.id, label: `${p.name} (${p.interestMethod})` }))}
                    />
                </FormField>
            </div>

            <div className={compare ? "grid gap-6 lg:grid-cols-2" : ""}>
                <div>
                    {compare && (
                        <h3 className="mb-2 text-sm font-semibold">
                            {product.name} ({product.interestMethod})
                        </h3>
                    )}
                    <PreviewResult productId={product.id} inputs={inputs} />
                </div>
                {compare && (
                    <div>
                        <h3 className="mb-2 text-sm font-semibold">
                            {compare.name} ({compare.interestMethod})
                        </h3>
                        <PreviewResult productId={compare.id} inputs={inputs} />
                        {!compare.allowedTenures.includes(Number(tenure)) && (
                            <p className="mt-2 text-xs text-amber-700">
                                This product does not allow {tenure} installments, so the server will refuse it.
                            </p>
                        )}
                    </div>
                )}
            </div>
        </section>
    );
}
