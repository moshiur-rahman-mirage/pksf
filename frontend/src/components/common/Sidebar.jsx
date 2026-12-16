import { NavLink } from "react-router-dom";
import { useAuth } from "@/auth/AuthContext";
import { getMenuItems } from "@/config/menu";

export default function Sidebar() {
    const { user } = useAuth();

    if (!user) return null;

    const items = getMenuItems(user.role);

    return (
        <aside className="w-56 shrink-0 bg-slate-900 text-slate-200">
            <nav aria-label="Main" className="flex flex-col gap-1 p-3">
                {items.map((item) => (
                    <NavLink
                        key={item.path}
                        to={item.path}
                        end={item.path === "/"}
                        className={({ isActive }) =>
                            `rounded px-3 py-2 text-sm ${
                                isActive
                                    ? "bg-slate-700 font-medium text-white"
                                    : "hover:bg-slate-800"
                            }`
                        }
                    >
                        {item.label}
                    </NavLink>
                ))}
            </nav>
        </aside>
    );
}
