import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { getBranch, listBranches } from "@/api/branches";
import { searchPos } from "@/api/pos";
import { FormField, Select } from "@/components/ui";

// PO -> Branch dependent dropdowns. The form only stores branchId.
// `initialBranchId` (edit mode) is used once to find which PO the branch belongs to.
export default function BranchPicker({ branchId, onChange, error, initialBranchId }) {
    const [poChoice, setPoChoice] = useState(null); // null = not touched, use the branch's PO

    const { data: initialBranch } = useQuery({
        queryKey: ["branch", String(initialBranchId)],
        queryFn: () => getBranch(initialBranchId),
        enabled: Boolean(initialBranchId),
    });

    const poId = poChoice ?? (initialBranch ? String(initialBranch.poId) : "");

    const { data: pos } = useQuery({
        queryKey: ["pos", "picker"],
        queryFn: () => searchPos({ size: 100, sort: "name,asc" }),
    });

    const { data: branches, isFetching } = useQuery({
        queryKey: ["branches", "picker", poId],
        queryFn: () => listBranches(poId, { size: 100, sort: "name,asc" }),
        enabled: Boolean(poId),
    });

    return (
        <>
            <FormField label="Partner organization" required>
                <Select
                    placeholder="Choose..."
                    value={poId}
                    onChange={(e) => {
                        setPoChoice(e.target.value);
                        onChange("");
                    }}
                    options={(pos?.content ?? []).map((p) => ({ value: p.id, label: `${p.name} (${p.code})` }))}
                />
            </FormField>
            <FormField label="Branch" required error={error} hint={poId && isFetching ? "Loading branches..." : undefined}>
                <Select
                    placeholder={poId ? "Choose..." : "Choose a PO first"}
                    disabled={!poId}
                    value={branchId}
                    onChange={(e) => onChange(e.target.value)}
                    options={(branches?.content ?? [])
                        .filter((b) => b.status === "ACTIVE" || String(b.id) === String(branchId))
                        .map((b) => ({ value: b.id, label: `${b.name} (${b.code})` }))}
                />
            </FormField>
        </>
    );
}
