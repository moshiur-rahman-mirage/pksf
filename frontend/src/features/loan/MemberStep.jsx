import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { searchMembers } from "@/api/members";
import { ErrorMessage, FormField, Input, Spinner, StatusBadge } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { maskNid } from "@/lib/nid";
import { useDebounce } from "@/lib/useDebounce";

// Typeahead: one request per pause in typing, only ACTIVE members (a blacklisted member cannot borrow).
export default function MemberStep({ member, onPick }) {
    const [text, setText] = useState("");
    const q = useDebounce(text.trim());

    const { data, isFetching, isError, error } = useQuery({
        queryKey: ["members", "typeahead", q],
        queryFn: () => searchMembers({ q, status: "ACTIVE", size: 8 }),
        enabled: q.length >= 2,
    });

    return (
        <div className="space-y-4">
            {member && (
                <div className="rounded border border-green-300 bg-green-50 p-3 text-sm">
                    Selected: <strong>{member.nameEn}</strong> ({member.memberNo}), {member.branchName}
                </div>
            )}

            <FormField label="Find a member" hint="Type at least 2 characters of the name, NID or phone.">
                <Input type="search" value={text} onChange={(e) => setText(e.target.value)} autoComplete="off" />
            </FormField>

            {isFetching && <Spinner size="sm" />}
            {isError && <ErrorMessage message={getErrorMessage(error)} />}
            {q.length >= 2 && !isFetching && data?.content.length === 0 && (
                <p className="text-sm text-gray-600">No active member matches “{q}”.</p>
            )}

            <ul className="divide-y rounded border border-gray-200 bg-white">
                {(data?.content ?? []).map((m) => (
                    <li key={m.id}>
                        <button
                            type="button"
                            onClick={() => onPick(m)}
                            className={`flex w-full items-center justify-between px-3 py-2 text-left text-sm hover:bg-gray-50 ${
                                member?.id === m.id ? "bg-green-50" : ""
                            }`}
                        >
                            <span>
                                <span className="font-medium">{m.nameEn}</span>{" "}
                                <span className="text-gray-500">
                                    {m.memberNo} · NID {maskNid(m.nid)} · {m.phone}
                                </span>
                            </span>
                            <StatusBadge status={m.status} />
                        </button>
                    </li>
                ))}
            </ul>
        </div>
    );
}
