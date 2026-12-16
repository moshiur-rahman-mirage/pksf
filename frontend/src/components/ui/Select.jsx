// options: [{ value, label }]
export default function Select({
    options = [],
    placeholder,
    invalid = false,
    className = "",
    ref,
    ...props
}) {
    return (
        <select
            ref={ref}
            aria-invalid={invalid || undefined}
            className={`block w-full rounded border bg-white p-2.5 text-sm disabled:bg-gray-100 ${
                invalid ? "border-red-500" : "border-gray-300"
            } ${className}`}
            {...props}
        >
            {placeholder && <option value="">{placeholder}</option>}
            {options.map((o) => (
                <option key={o.value} value={o.value}>
                    {o.label}
                </option>
            ))}
        </select>
    );
}
