import { useSyncExternalStore } from "react";
import { subscribe, getToasts, toast } from "@/lib/toast";

const STYLES = {
    success: "border-green-300 bg-green-50 text-green-800",
    error: "border-red-300 bg-red-50 text-red-800",
    info: "border-blue-300 bg-blue-50 text-blue-800",
};

export default function Toaster() {
    const toasts = useSyncExternalStore(subscribe, getToasts);

    return (
        // aria-live: screen readers announce new toasts without moving focus
        <div aria-live="polite" className="fixed right-4 top-4 z-50 flex w-80 flex-col gap-2">
            {toasts.map((t) => (
                <div
                    key={t.id}
                    role={t.type === "error" ? "alert" : "status"}
                    className={`flex items-start justify-between gap-3 rounded border p-3 text-sm shadow ${STYLES[t.type]}`}
                >
                    <span>{t.message}</span>
                    <button
                        type="button"
                        aria-label="Dismiss"
                        onClick={() => toast.dismiss(t.id)}
                        className="font-bold leading-none"
                    >
                        ×
                    </button>
                </div>
            ))}
        </div>
    );
}
