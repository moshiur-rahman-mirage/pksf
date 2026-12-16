import { Link } from "react-router-dom";

export default function Forbidden() {
    return (
        <div className="mt-24 text-center">
            <h1 className="text-5xl font-extrabold text-red-400">403</h1>
            <p className="mt-2 text-xl font-semibold">You do not have access to this page</p>
            <Link to="/" className="mt-6 inline-block rounded bg-slate-800 px-4 py-2 text-white">
                Go back
            </Link>
        </div>
    );
}
