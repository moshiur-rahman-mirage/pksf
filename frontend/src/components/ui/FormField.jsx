import { Children, cloneElement, isValidElement, useId } from "react";


export default function FormField({ label, error, hint, required = false, id, children }) {
    const autoId = useId();
    const fieldId = id ?? autoId;
    const errorId = `${fieldId}-error`;
    const hintId = `${fieldId}-hint`;

    const describedBy = [error && errorId, hint && hintId].filter(Boolean).join(" ") || undefined;

    const child = Children.only(children);
    const control = isValidElement(child)
        ? cloneElement(child, {
              id: fieldId,
              invalid: Boolean(error),
              "aria-describedby": describedBy,
          })
        : child;

    return (
        <div>
            {label && (
                <label htmlFor={fieldId} className="mb-1 block text-sm font-medium">
                    {label}
                    {required && <span className="text-red-600"> *</span>}
                </label>
            )}
            {control}
            {hint && !error && (
                <p id={hintId} className="mt-1 text-xs text-gray-500">
                    {hint}
                </p>
            )}
            {error && (
                <p id={errorId} role="alert" className="mt-1 text-sm text-red-600">
                    {error}
                </p>
            )}
        </div>
    );
}
