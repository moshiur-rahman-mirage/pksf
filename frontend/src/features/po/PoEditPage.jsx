import { useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { getPo } from "@/api/pos";
import { ErrorMessage, Spinner } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import PoForm from "./PoForm";

export default function PoEditPage() {
    const { id } = useParams();

    const { data: po, isLoading, isError, error } = useQuery({
        queryKey: ["po", id],
        queryFn: () => getPo(id),
    });

    if (isLoading) return <Spinner size="lg" />;
    if (isError) return <ErrorMessage message={getErrorMessage(error)} />;

    // key: loading a different PO gives a fresh form with its own default values
    return <PoForm key={po.id} po={po} />;
}
