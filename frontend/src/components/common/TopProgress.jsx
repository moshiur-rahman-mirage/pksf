import { useIsFetching, useIsMutating } from "@tanstack/react-query";

// Thin bar at the very top while any query or mutation is in flight.
export default function TopProgress() {
    const busy = useIsFetching() + useIsMutating() > 0;
    return (
        <div
            role="progressbar"
            aria-hidden={!busy}
            aria-label="Loading"
            className={`fixed inset-x-0 top-0 z-50 h-1 overflow-hidden bg-transparent transition-opacity ${busy ? "opacity-100" : "opacity-0"}`}
        >
            <div className="h-full w-1/3 animate-[progress_1s_ease-in-out_infinite] bg-blue-600" />
        </div>
    );
}
