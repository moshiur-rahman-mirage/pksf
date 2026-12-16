import { Link } from "react-router-dom";

// Ported from the restaurant ErrorPage.jsx (used as the router errorElement and 404).
export default function ErrorPage() {
    return (
        <div className="mt-40 text-center">
            <h2 className="text-6xl font-extrabold text-red-400">SORRY</h2>
            <h3 className="mt-2 text-2xl font-bold">Something went wrong or the page was not found</h3>
            <Link
                to="/"
                className="mt-6 inline-block rounded bg-slate-800 px-4 py-2 text-white"
            >
                Go back
            </Link>
        </div>
    );
}
