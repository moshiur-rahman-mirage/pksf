import { createBrowserRouter } from "react-router-dom";
import Main from "@/layouts/Main";
import Home from "@/pages/Home";
import Login from "@/pages/Login";
import ErrorPage from "@/pages/ErrorPage";
import Playground from "@/pages/Playground";
import ProtectedRoute from "@/routes/ProtectedRoute";

// Ported from the restaurant Routers/Router.jsx: one layout route with children.
const router = createBrowserRouter([
    {
        path: "/",
        element: <Main />,
        errorElement: <ErrorPage />,
        children: [
            {
                index: true,
                element: (
                    <ProtectedRoute>
                        <Home />
                    </ProtectedRoute>
                ),
            },
            { path: "login", element: <Login /> },
            { path: "playground", element: <Playground /> }, // TEMPORARY (F3.1)
            { path: "*", element: <ErrorPage /> },
        ],
    },
]);

export default router;
