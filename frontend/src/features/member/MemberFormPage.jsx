import { useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { getMember } from "@/api/members";
import { ErrorMessage, Spinner } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import MemberForm from "./MemberForm";

// /members/new  -> create;  /members/:id/edit -> edit
export default function MemberFormPage() {
    const { id } = useParams();

    const { data: member, isLoading, isError, error } = useQuery({
        queryKey: ["member", id],
        queryFn: () => getMember(id),
        enabled: Boolean(id),
    });

    if (!id) return <MemberForm />;
    if (isLoading) return <Spinner size="lg" />;
    if (isError) return <ErrorMessage message={getErrorMessage(error)} />;
    return <MemberForm key={member.id} member={member} />;
}
