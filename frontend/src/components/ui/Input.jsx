// React 19: `ref` is a normal prop, so this works with react-hook-form's register().
export default function Input({ invalid = false, className = "", ref, ...props }) {
    return (
        <input
            ref={ref}
            aria-invalid={invalid || undefined}
            className={`block w-full rounded border p-2.5 text-sm disabled:bg-gray-100 ${
                invalid ? "border-red-500" : "border-gray-300"
            } ${className}`}
            {...props}
        />
    );
}
