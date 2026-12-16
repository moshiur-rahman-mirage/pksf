import { useState } from "react";
import { Navigate, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "@/auth/AuthContext";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useMutation } from "@tanstack/react-query";
const loginSchema = z.object({
    email: z.string().min(1, "Email is required").email("Enter a valid email"),
    password: z.string().min(1, "Password is required"),
});
function getLoginError(err) {
    const status = err.response?.status;
    if (status === 401) return "Invalid email or password.";
    return err.response?.data?.detail ?? "Login failed. Please try again.";
}
export default function Login() {
    const { login, isAuthenticated, loading } = useAuth();
    const navigate = useNavigate();
    const location = useLocation();

    const [error, setError] = useState("");
    const [submitting, setSubmitting] = useState(false);

    const from = location.state?.from?.pathname ?? "/";
    const {
        register,
        handleSubmit,
        formState: { errors },
    } = useForm({ resolver: zodResolver(loginSchema) });

    const mutation = useMutation({
        mutationFn: ({ email, password }) => login(email, password),
        onSuccess: (user) => {
            console.log("Logged in, role:", user?.role);
            navigate(from, { replace: true });
        },
    });

    // don't flash the form while a reload is restoring the session
    if (loading) {
        return <p className="p-8 text-center text-gray-600">Restoring session...</p>;
    }

    if (isAuthenticated) {
        return <Navigate to={from} replace />;
    }

    return (
        <section className="mx-auto mt-16 w-full max-w-md rounded-lg bg-white p-8 shadow">
            <h1 className="mb-6 text-2xl font-bold">Sign in to your account</h1>

            <form onSubmit={handleSubmit((data) => mutation.mutate(data))} noValidate className="space-y-4">
                <div>
                    <label htmlFor="email" className="mb-1 block text-sm font-medium">Your email</label>
                    <input
                        id="email"
                        type="email"
                        autoComplete="username"
                        className="block w-full rounded border border-gray-300 p-2.5 text-sm"
                        {...register("email")}
                    />
                    {errors.email && <p className="mt-1 text-sm text-red-600">{errors.email.message}</p>}
                </div>

                <div>
                    <label htmlFor="password" className="mb-1 block text-sm font-medium">Password</label>
                    <input
                        id="password"
                        type="password"
                        autoComplete="current-password"
                        className="block w-full rounded border border-gray-300 p-2.5 text-sm"
                        {...register("password")}
                    />
                    {errors.password && <p className="mt-1 text-sm text-red-600">{errors.password.message}</p>}
                </div>

                {mutation.isError && (
                    <div className="rounded border border-red-300 bg-red-50 p-3 text-sm text-red-700">
                        {getLoginError(mutation.error)}
                    </div>
                )}

                <button
                    type="submit"
                    disabled={mutation.isPending}
                    className="w-full rounded bg-slate-800 px-5 py-2.5 text-sm font-medium text-white hover:bg-slate-700 disabled:opacity-50"
                >
                    {mutation.isPending ? "Signing in..." : "Sign in"}
                </button>
            </form>
        </section>
    );
}
