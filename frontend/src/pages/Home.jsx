import { useAuth } from "@/auth/AuthContext";

// Dashboard placeholder (F2.1). Doubles as the F1.6 check: shows the current email.
export default function Home() {
    const { user } = useAuth();

    return (
        <div>
            <h1 className="text-2xl font-bold">Dashboard</h1>
            <p className="mt-2">Logged in as: {user?.email}</p>
            <p>Role: {user?.role}</p>
        </div>
    );
}
