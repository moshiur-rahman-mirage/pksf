import { useEffect, useState } from "react";
import { Button, Input, Select } from "@/components/ui";
import { useDebounce } from "@/lib/useDebounce";
import { PO_STATUSES } from "@/types/po";

// One search box (matches name, code or district on the backend) plus a status dropdown.
// The box keeps its own state so typing is instant; the URL updates 400 ms after you stop.
export default function PoFilters({ search, status, setSearch, setFilter, clearAll }) {
    const [text, setText] = useState(search);
    const debounced = useDebounce(text);

    useEffect(() => {
        if (debounced !== search) setSearch(debounced);
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [debounced]);

    const hasFilters = Boolean(text || status);

    return (
        <div className="flex flex-1 flex-wrap items-center gap-3">
            <div className="w-72">
                <Input
                    type="search"
                    aria-label="Search partner organizations"
                    placeholder="Search name, code or district..."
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
                    options={PO_STATUSES.map((s) => ({ value: s, label: s }))}
                />
            </div>

            {hasFilters && (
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
