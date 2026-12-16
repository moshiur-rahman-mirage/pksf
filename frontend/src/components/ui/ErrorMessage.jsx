export default function ErrorMessage({ message, className = "" }) {
    if (!message) return null;
    return (
        <div
            role="alert"
            className={`rounded border border-red-300 bg-red-50 p-3 text-sm text-red-700 ${className}`}
        >
            {message}
        </div>
    );
}
