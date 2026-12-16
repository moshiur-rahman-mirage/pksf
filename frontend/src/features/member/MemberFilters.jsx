import { useEffect, useState } from "react";
import { Button, Input, Select } from "@/components/ui";
import { useDebounce } from "@/lib/useDebounce";
import { MEMBER_STATUSES } from "@/types/member";

export default function MemberFilters({ search, status, setSearch, setFilter, clearAll }) {
    const [text, setText] = useState(search);
    const debounced = useDebounce(text);

    useEffect(() => {
        if (debounced !== search) setSearch(debounced);
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [debounced]);

    return (
        <div className="flex flex-1 flex-wrap items-center gap-3">
            <div className="w-72">
                <Input
                    type="search"
                    aria-label="Search members"
                    placeholder="Search name, NID or phone..."
                    value={text}
                    onChange={(e) => setText(e.target.value)}
                />
            </div>
            <div className="w-44">
                <Select
                    aria-label="Status"
                    placeholder="All statuses"
                    value={status}
                    onChange={(e) => setFilter("status", e.target.value)}
                    options={MEMBER_STATUSES.map((s) => ({ value: s, label: s }))}
                />
            </div>
            {(text || status) && (
                <Button
                    variant="ghost"
                    onClick={() => {
                        setText("");
                        clearAll();
                    }}
                >
                    Clear filters
                </Button>
            )}
        </div>
    );
}
