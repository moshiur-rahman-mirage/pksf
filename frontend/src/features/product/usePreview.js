import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { previewSchedule } from "@/api/products";
import { useDebounce } from "@/lib/useDebounce";

// Debounced live preview. Returns the query plus whether the inputs are valid enough to ask the server.
export function usePreview(productId, { amount, tenure, startDate }) {
    // debounce primitives (an object would be a new value on every render)
    const dAmount = useDebounce(amount, 500);
    const dTenure = useDebounce(tenure, 500);
    const dStart = useDebounce(startDate, 500);
    const debounced = { amount: dAmount, tenure: dTenure, startDate: dStart };
    const valid =
        Boolean(productId) &&
        /^\d{1,13}(\.\d{1,2})?$/.test(debounced.amount) &&
        Number(debounced.amount) > 0 &&
        /^\d+$/.test(String(debounced.tenure));

    const query = useQuery({
        queryKey: ["preview", String(productId), dAmount, dTenure, dStart],
        queryFn: () =>
            previewSchedule(productId, {
                amount: Number(debounced.amount),
                tenure: Number(debounced.tenure),
                ...(debounced.startDate ? { startDate: debounced.startDate } : {}),
            }),
        enabled: valid,
        placeholderData: keepPreviousData,
        retry: false,
    });

    return { ...query, valid };
}
