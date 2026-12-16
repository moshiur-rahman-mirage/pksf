import { Outlet } from "react-router-dom";
import Navbar from "@/components/common/Navbar";
import Sidebar from "@/components/common/Sidebar";

// Navbar on top; sidebar (only when logged in) + page content below.
export default function Main() {
    return (
        <div className="flex min-h-screen flex-col bg-gray-50">
            <Navbar />
            <div className="flex flex-1">
                <Sidebar />
                <main className="flex-1 p-4">
                    <Outlet />
                </main>
            </div>
        </div>
    );
}
