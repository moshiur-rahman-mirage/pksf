import { useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { getProduct } from "@/api/products";
import { ErrorMessage, Spinner } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import ProductForm from "./ProductForm";

// /products/new -> create;  /products/:id/edit -> edit
export default function ProductFormPage() {
    const { id } = useParams();

    const { data: product, isLoading, isError, error } = useQuery({
        queryKey: ["product", id],
        queryFn: () => getProduct(id),
        enabled: Boolean(id),
    });

    if (!id) return <ProductForm />;
    if (isLoading) return <Spinner size="lg" />;
    if (isError) return <ErrorMessage message={getErrorMessage(error)} />;
    return <ProductForm key={product.id} product={product} />;
}
