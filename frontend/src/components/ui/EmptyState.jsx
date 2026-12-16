export default function EmptyState({ title = "Nothing here yet", description, action }) {
    return (
        <div className="rounded border border-dashed border-gray-300 p-8 text-center">
            <p className="font-medium text-gray-700">{title}</p>
            {description && <p className="mt-1 text-sm text-gray-500">{description}</p>}
            {action && <div className="mt-4">{action}</div>}
        </div>
    );
}
