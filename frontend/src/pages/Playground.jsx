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
} from "@/components/ui";
import { useDebounce } from "@/lib/useDebounce";
import { usePageParams } from "@/lib/usePageParams";

// TEMPORARY (F3.1): remove this page and its route when the kit is verified.
function Section({ title, children }) {
    return (
        <section className="mb-8">
            <h2 className="mb-3 text-lg font-semibold">{title}</h2>
            <div className="flex flex-wrap items-center gap-3">{children}</div>
        </section>
    );
}

const demoSchema = z.object({
    name: z.string().min(1, "Name is required"),
    status: z.string().min(1, "Pick a status"),
});

export default function Playground() {
    const {
        register,
        handleSubmit,
        formState: { errors },
    } = useForm({ resolver: zodResolver(demoSchema) });

    const [loading, setLoading] = useState(false);
    const [text, setText] = useState("");
    const debouncedText = useDebounce(text, 400);
    const params = usePageParams();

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
                    <FormField label="Status" error={errors.status?.message}>
                        <Select
                            placeholder="Choose..."
                            options={[{ value: "ACTIVE", label: "Active" }]}
                            {...register("status")}
                        />
                    </FormField>
                    <Button type="submit">Submit</Button>
                </form>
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
