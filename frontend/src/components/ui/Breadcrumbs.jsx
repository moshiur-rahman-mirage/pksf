import { Link } from "react-router-dom";

// items: [{ label, to? }]. The last item is the current page and is not a link.
export default function Breadcrumbs({ items }) {
    return (
        <nav aria-label="Breadcrumb" className="mb-3 text-sm text-gray-500">
            <ol className="flex flex-wrap items-center gap-1">
                {items.map((item, i) => {
                    const last = i === items.length - 1;
                    return (
                        <li key={i} className="flex items-center gap-1">
                            {item.to && !last ? (
                                <Link to={item.to} className="text-blue-600 hover:underline">
                                    {item.label}
                                </Link>
                            ) : (
                                <span aria-current={last ? "page" : undefined} className={last ? "text-gray-800" : ""}>
                                    {item.label}
                                </span>
                            )}
                            {!last && <span aria-hidden="true">/</span>}
                        </li>
                    );
                })}
            </ol>
        </nav>
    );
}
