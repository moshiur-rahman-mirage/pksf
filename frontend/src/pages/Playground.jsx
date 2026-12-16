import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import {
    Button,
    Input,
    Select,
    Badge,
    Spinner,
    EmptyState,
    ErrorMessage,
    FormField,
    DataTable,
    StatusBadge,
    Modal,
    ConfirmDialog,
} from "@/components/ui";
import { useDebounce } from "@/lib/useDebounce";
import { usePageParams } from "@/lib/usePageParams";
import { formatMoney, formatDate } from "@/lib/format";
import { toast } from "@/lib/toast";
import { getErrorMessage, applyFieldErrors } from "@/lib/apiError";

// TEMPORARY (F3.1): remove this page and its route when the kit is verified.
function Section({ title, children }) {
    return (
        <section className="mb-8">
            <h2 className="mb-3 text-lg font-semibold">{title}</h2>
            <div className="flex flex-wrap items-center gap-3">{children}</div>
        </section>
    );
}

// fake data for the DataTable demo
const STATUSES = ["ACTIVE", "INACTIVE", "BLACKLISTED", "EXITED"];
const FAKE_ROWS = Array.from({ length: 134 }, (_, i) => ({
    id: i + 1,
    name: `Member ${String(i + 1).padStart(3, "0")}`,
    status: STATUSES[i % STATUSES.length],
    balance: String((i + 1) * 1234.5),
    joined: `2026-${String((i % 12) + 1).padStart(2, "0")}-${String((i % 28) + 1).padStart(2, "0")}`,
}));

// What axios throws for a backend 400 with field errors (F3.9 fake)
const fakeBadRequest = () => ({
    response: {
        status: 400,
        data: {
            title: "Validation failed",
            status: 400,
            detail: "One or more fields are invalid",
            errors: { nid: "NID must be 10, 13 or 17 digits" },
        },
    },
});

const demoSchema = z.object({
    name: z.string().min(1, "Name is required"),
    nid: z.string().optional(),
    status: z.string().min(1, "Pick a status"),
});

export default function Playground() {
    const {
        register,
        handleSubmit,
        setError,
        formState: { errors },
    } = useForm({ resolver: zodResolver(demoSchema) });

    const simulateServerError = () => {
        const err = fakeBadRequest();
        // field errors go on the fields; anything else becomes a toast
        if (!applyFieldErrors(err, setError)) toast.error(getErrorMessage(err));
    };

    const [loading, setLoading] = useState(false);
    const [text, setText] = useState("");
    const debouncedText = useDebounce(text, 400);
    const params = usePageParams();

    // DataTable demo (local state, so it does not fight the URL demo above)
    const [tPage, setTPage] = useState(0);
    const [tSize, setTSize] = useState(10);
    const [tSort, setTSort] = useState("");
    const [tLoading, setTLoading] = useState(false);
    const [tEmpty, setTEmpty] = useState(false);
    const sortedRows = (() => {
        if (tEmpty) return [];
        const [field, dir] = tSort.split(",");
        if (!field) return FAKE_ROWS;
        const mult = dir === "desc" ? -1 : 1;
        return [...FAKE_ROWS].sort((a, b) => {
            const x = field === "balance" ? Number(a[field]) : a[field];
            const y = field === "balance" ? Number(b[field]) : b[field];
            return x > y ? mult : x < y ? -mult : 0;
        });
    })();
    const pageRows = sortedRows.slice(tPage * tSize, tPage * tSize + tSize);

    // Modal / ConfirmDialog demo
    const [modalOpen, setModalOpen] = useState(false);
    const [confirmOpen, setConfirmOpen] = useState(false);
    const [confirming, setConfirming] = useState(false);
    const [confirmResult, setConfirmResult] = useState("");

    // F3.3: should log once, ~400 ms after you stop typing
    useEffect(() => {
        console.log("debounced value:", debouncedText);
    }, [debouncedText]);

    const clickLoad = () => {
        setLoading(true);
        setTimeout(() => setLoading(false), 1500);
    };

    return (
        <div>
            <h1 className="mb-6 text-2xl font-bold">UI playground</h1>

            <Section title="Button variants">
                <Button>Primary</Button>
                <Button variant="secondary">Secondary</Button>
                <Button variant="danger">Danger</Button>
                <Button variant="ghost">Ghost</Button>
                <Button disabled>Disabled</Button>
            </Section>

            <Section title="Button sizes and loading">
                <Button size="sm">Small</Button>
                <Button size="md">Medium</Button>
                <Button size="lg">Large</Button>
                <Button loading={loading} onClick={clickLoad}>
                    {loading ? "Saving..." : "Click to load"}
                </Button>
                <Button loading>Always loading</Button>
            </Section>

            <Section title="Input">
                <div className="w-64"><Input placeholder="Normal" /></div>
                <div className="w-64"><Input placeholder="Invalid" invalid /></div>
                <div className="w-64"><Input placeholder="Disabled" disabled /></div>
            </Section>

            <Section title="Select">
                <div className="w-64">
                    <Select
                        placeholder="Choose a status"
                        options={[
                            { value: "ACTIVE", label: "Active" },
                            { value: "INACTIVE", label: "Inactive" },
                        ]}
                    />
                </div>
                <div className="w-64">
                    <Select invalid options={[{ value: "x", label: "Invalid select" }]} />
                </div>
            </Section>

            <Section title="FormField (F3.2): click a label, submit empty">
                <form
                    noValidate
                    onSubmit={handleSubmit((d) => console.log("valid", d))}
                    className="w-64 space-y-4"
                >
                    <FormField label="Name" required hint="As on the NID" error={errors.name?.message}>
                        <Input {...register("name")} />
                    </FormField>
                    <FormField label="NID" error={errors.nid?.message}>
                        <Input {...register("nid")} />
                    </FormField>
                    <FormField label="Status" error={errors.status?.message}>
                        <Select
                            placeholder="Choose..."
                            options={[{ value: "ACTIVE", label: "Active" }]}
                            {...register("status")}
                        />
                    </FormField>
                    <Button type="submit">Submit</Button>
                    <Button type="button" variant="danger" onClick={simulateServerError}>
                        Simulate 400 (nid)
                    </Button>
                </form>
            </Section>

            <Section title="Toasts (F3.8) + getErrorMessage (F3.9)">
                <Button onClick={() => toast.success("Saved successfully")}>Success toast</Button>
                <Button variant="danger" onClick={() => toast.error("Something failed")}>Error toast</Button>
                <Button variant="secondary" onClick={() => toast.error(getErrorMessage({ response: { status: 409, data: { detail: "PO code already exists" } } }))}>
                    409 with detail
                </Button>
                <Button variant="secondary" onClick={() => toast.error(getErrorMessage({ response: { status: 500, data: "" } }))}>
                    500 no body
                </Button>
                <Button variant="secondary" onClick={() => toast.error(getErrorMessage({ request: {}, message: "Network Error" }))}>
                    Network error
                </Button>
            </Section>

            <Section title="useDebounce (F3.3): type fast, watch the console">
                <div className="w-64">
                    <Input
                        placeholder="Type here"
                        value={text}
                        onChange={(e) => setText(e.target.value)}
                    />
                </div>
                <span className="text-sm text-gray-600">
                    typed: "{text}" | debounced: "{debouncedText}"
                </span>
            </Section>

            <Section title="usePageParams (F3.4): change a value, watch the URL, then reload">
                <Button size="sm" variant="secondary" onClick={() => params.setPage(Math.max(0, params.page - 1))}>
                    Prev
                </Button>
                <span className="text-sm">page {params.page}</span>
                <Button size="sm" variant="secondary" onClick={() => params.setPage(params.page + 1)}>
                    Next
                </Button>
                <div className="w-28">
                    <Select
                        value={params.size}
                        onChange={(e) => params.setSize(Number(e.target.value))}
                        options={[10, 20, 50].map((n) => ({ value: n, label: `${n} / page` }))}
                    />
                </div>
                <Button size="sm" variant="secondary" onClick={() => params.setSort("name,asc")}>
                    Sort name asc
                </Button>
                <Button size="sm" variant="secondary" onClick={() => params.setSort("name,desc")}>
                    Sort name desc
                </Button>
                <div className="w-48">
                    <Input
                        placeholder="Search..."
                        value={params.search}
                        onChange={(e) => params.setSearch(e.target.value)}
                    />
                </div>
                <Button size="sm" variant="ghost" onClick={params.clear}>
                    Clear
                </Button>
                <span className="text-sm text-gray-600">
                    {JSON.stringify({ page: params.page, size: params.size, sort: params.sort, search: params.search })}
                </span>
            </Section>

            <Section title="Helpers + StatusBadge (F3.6)">
                <span>{formatMoney("12000")}</span>
                <span>{formatMoney("1234567.5")}</span>
                <span>{formatMoney(null)}</span>
                <span>{formatDate("2026-12-16")}</span>
                {STATUSES.map((s) => (
                    <StatusBadge key={s} status={s} />
                ))}
            </Section>

            <section className="mb-8">
                <h2 className="mb-3 text-lg font-semibold">DataTable (F3.5)</h2>
                <div className="mb-3 flex gap-2">
                    <Button size="sm" variant="secondary" onClick={() => { setTLoading(true); setTimeout(() => setTLoading(false), 1200); }}>
                        Show loading
                    </Button>
                    <Button size="sm" variant="secondary" onClick={() => { setTEmpty((v) => !v); setTPage(0); }}>
                        Toggle empty
                    </Button>
                </div>
                <DataTable
                    loading={tLoading}
                    data={pageRows}
                    sort={tSort}
                    onSort={(s) => { setTSort(s); setTPage(0); }}
                    emptyTitle="No members found"
                    emptyDescription="Try changing your filters."
                    columns={[
                        { key: "name", header: "Name", sortable: true },
                        { key: "status", header: "Status", render: (r) => <StatusBadge status={r.status} /> },
                        { key: "balance", header: "Balance", sortable: true, className: "text-right", render: (r) => formatMoney(r.balance) },
                        { key: "joined", header: "Joined", sortable: true, render: (r) => formatDate(r.joined) },
                    ]}
                    pagination={{
                        page: tPage,
                        size: tSize,
                        totalElements: sortedRows.length,
                        onPageChange: setTPage,
                        onSizeChange: (n) => { setTSize(n); setTPage(0); },
                    }}
                />
            </section>

            <Section title="Modal + ConfirmDialog (F3.7): try Esc, backdrop click, Tab">
                <Button variant="secondary" onClick={() => setModalOpen(true)}>Open modal</Button>
                <Button variant="danger" onClick={() => setConfirmOpen(true)}>Deactivate?</Button>
                {confirmResult && <span className="text-sm text-gray-600">{confirmResult}</span>}

                <Modal
                    open={modalOpen}
                    onClose={() => setModalOpen(false)}
                    title="A plain modal"
                    footer={<Button onClick={() => setModalOpen(false)}>Close</Button>}
                >
                    <p className="mb-3">Press Esc, click outside, or use Tab: focus stays inside.</p>
                    <Input placeholder="Focusable input" />
                </Modal>

                <ConfirmDialog
                    open={confirmOpen}
                    title="Deactivate this PO?"
                    message="Members under it will no longer be able to take new loans."
                    confirmLabel="Deactivate"
                    loading={confirming}
                    onCancel={() => { setConfirmOpen(false); setConfirmResult("Cancelled"); }}
                    onConfirm={() => {
                        setConfirming(true);
                        setTimeout(() => {
                            setConfirming(false);
                            setConfirmOpen(false);
                            setConfirmResult("Confirmed");
                        }, 1000);
                    }}
                />
            </Section>

            <Section title="Badge">
                <Badge>Gray</Badge>
                <Badge color="green">Active</Badge>
                <Badge color="red">Blacklisted</Badge>
                <Badge color="yellow">Pending</Badge>
                <Badge color="blue">SUPER_ADMIN</Badge>
            </Section>

            <Section title="Spinner">
                <Spinner size="sm" />
                <Spinner size="md" />
                <Spinner size="lg" />
            </Section>

            <Section title="EmptyState">
                <div className="w-full max-w-md">
                    <EmptyState
                        title="No members found"
                        description="Try changing your filters."
                        action={<Button size="sm">Add member</Button>}
                    />
                </div>
            </Section>

            <Section title="ErrorMessage">
                <div className="w-full max-w-md">
                    <ErrorMessage message="Could not load partner organizations." />
                </div>
            </Section>
        </div>
    );
}
