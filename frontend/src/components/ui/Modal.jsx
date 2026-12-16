import { useEffect, useRef } from "react";

// Uses the native <dialog> element opened with showModal(). The browser gives us:
export default function Modal({ open, onClose, title, children, footer }) {
    const ref = useRef(null);

    useEffect(() => {
        const dialog = ref.current;
        if (!dialog) return;
        if (open && !dialog.open) dialog.showModal();
        if (!open && dialog.open) dialog.close();
    }, [open]);

    return (
        <dialog
            ref={ref}
            aria-labelledby="modal-title"
            onCancel={(e) => {
                e.preventDefault(); // let React state decide
                onClose();
            }}
            onClick={(e) => {
                // a click on the dialog element itself (not its content) = backdrop click
                if (e.target === ref.current) onClose();
            }}
            className="m-auto w-full max-w-md rounded-lg p-0 shadow-xl backdrop:bg-black/40"
        >
            {open && (
                <div className="p-6">
                    <h2 id="modal-title" className="mb-3 text-lg font-semibold">
                        {title}
                    </h2>
                    <div className="text-sm text-gray-700">{children}</div>
                    {footer && <div className="mt-6 flex justify-end gap-2">{footer}</div>}
                </div>
            )}
        </dialog>
    );
}
