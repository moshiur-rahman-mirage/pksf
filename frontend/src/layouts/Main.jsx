import { Outlet } from "react-router-dom";
import Navbar from "@/components/common/Navbar";

// Ported from the restaurant Layout/Main.jsx: navbar + <Outlet />
export default function Main() {
    return (
        <div className="min-h-screen bg-gray-50">
            <Navbar />
            <main className="mx-auto max-w-7xl p-4">
                <Outlet />
            </main>
        </div>
    );
}
