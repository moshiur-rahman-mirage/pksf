import { createBrowserRouter } from "react-router-dom";
import Main from "@/layouts/Main";
import Home from "@/pages/Home";
import Login from "@/pages/Login";
import ErrorPage from "@/pages/ErrorPage";
import PoEditPage from "@/features/po/PoEditPage";
import PoFormPage from "@/features/po/PoFormPage";
import PoListPage from "@/features/po/PoListPage";
import Playground from "@/pages/Playground";
import Forbidden from "@/pages/Forbidden";
import ProtectedRoute from "@/routes/ProtectedRoute";
import RoleRoute from "@/routes/RoleRoute";
import { PO_MANAGER_ROLES } from "@/lib/permissions";
import PoDetailPage from "@/features/po/PoDetailPage";
import BranchDetailPage from "@/features/branch/BranchDetailPage";
import MemberListPage from "@/features/member/MemberListPage";
import MemberDetailPage from "@/features/member/MemberDetailPage";
import MemberFormPage from "@/features/member/MemberFormPage";
import ProductListPage from "@/features/product/ProductListPage";
import ProductDetailPage from "@/features/product/ProductDetailPage";
import ProductFormPage from "@/features/product/ProductFormPage";
import UserListPage from "@/features/user/UserListPage";
import { LOAN_APPLY_ROLES, USER_ADMIN_ROLES } from "@/lib/permissions";
import LoanListPage from "@/features/loan/LoanListPage";
import LoanWizardPage from "@/features/loan/LoanWizardPage";
import LoanDetailPage from "@/features/loan/LoanDetailPage";
import CollectPage from "@/features/repayment/CollectPage";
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
            {
                path: "pos",
                element: (
                    <ProtectedRoute>
                        <PoListPage />
                    </ProtectedRoute>
                ),
            },
            {
                path: "pos/new",
                element: (
                    <ProtectedRoute>
                        <RoleRoute allow={PO_MANAGER_ROLES}>
                            <PoFormPage />
                        </RoleRoute>
                    </ProtectedRoute>
                ),
            },
            {
                path: "pos/:id/edit",
                element: (
                    <ProtectedRoute>
                        <RoleRoute allow={PO_MANAGER_ROLES}>
                            <PoEditPage />
                        </RoleRoute>
                    </ProtectedRoute>
                ),
            },
            {
                path: "pos/:id",
                element: (
                    <ProtectedRoute>
                        <PoDetailPage />
                    </ProtectedRoute>
                )
            },
            {
                path: "branches/:id",
                element: (
                    <ProtectedRoute>
                        <BranchDetailPage />
                    </ProtectedRoute>
                ),
            },
            {
                path: "members",
                element: (
                    <ProtectedRoute>
                        <MemberListPage />
                    </ProtectedRoute>
                ),
            },
            {
                path: "members/new",
                element: (
                    <ProtectedRoute>
                        <RoleRoute allow={PO_MANAGER_ROLES}>
                            <MemberFormPage />
                        </RoleRoute>
                    </ProtectedRoute>
                ),
            },
            {
                path: "members/:id",
                element: (
                    <ProtectedRoute>
                        <MemberDetailPage />
                    </ProtectedRoute>
                ),
            },
            {
                path: "members/:id/edit",
                element: (
                    <ProtectedRoute>
                        <RoleRoute allow={PO_MANAGER_ROLES}>
                            <MemberFormPage />
                        </RoleRoute>
                    </ProtectedRoute>
                ),
            },
            {
                path: "products",
                element: (
                    <ProtectedRoute>
                        <ProductListPage />
                    </ProtectedRoute>
                ),
            },
            {
                path: "products/new",
                element: (
                    <ProtectedRoute>
                        <RoleRoute allow={PO_MANAGER_ROLES}>
                            <ProductFormPage />
                        </RoleRoute>
                    </ProtectedRoute>
                ),
            },
            {
                path: "products/:id",
                element: (
                    <ProtectedRoute>
                        <ProductDetailPage />
                    </ProtectedRoute>
                ),
            },
            {
                path: "products/:id/edit",
                element: (
                    <ProtectedRoute>
                        <RoleRoute allow={PO_MANAGER_ROLES}>
                            <ProductFormPage />
                        </RoleRoute>
                    </ProtectedRoute>
                ),
            },
            {
                path: "users",
                element: (
                    <ProtectedRoute>
                        <RoleRoute allow={USER_ADMIN_ROLES}>
                            <UserListPage />
                        </RoleRoute>
                    </ProtectedRoute>
                ),
            },
            {
                path: "loans",
                element: (
                    <ProtectedRoute>
                        <LoanListPage />
                    </ProtectedRoute>
                ),
            },
            {
                path: "loans/new",
                element: (
                    <ProtectedRoute>
                        <RoleRoute allow={LOAN_APPLY_ROLES}>
                            <LoanWizardPage />
                        </RoleRoute>
                    </ProtectedRoute>
                ),
            },
            {
                path: "loans/:id",
                element: (
                    <ProtectedRoute>
                        <LoanDetailPage />
                    </ProtectedRoute>
                ),
            },
            {
                path: "collect",
                element: (
                    <ProtectedRoute>
                        <RoleRoute allow={LOAN_APPLY_ROLES}>
                            <CollectPage />
                        </RoleRoute>
                    </ProtectedRoute>
                ),
            },
            { path: "login", element: <Login /> },
            { path: "403", element: <Forbidden /> },
            { path: "playground", element: <Playground /> }, // TEMPORARY (F3.1)
            { path: "*", element: <ErrorPage /> },
        ],
    },
]);

export default router;
