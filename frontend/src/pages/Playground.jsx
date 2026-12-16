import { useState } from "react";
import {
    Button,
    Input,
    Select,
    Badge,
    Spinner,
    EmptyState,
    ErrorMessage,
} from "@/components/ui";

// TEMPORARY (F3.1): remove this page and its route when the kit is verified.
function Section({ title, children }) {
    return (
        <section className="mb-8">
            <h2 className="mb-3 text-lg font-semibold">{title}</h2>
            <div className="flex flex-wrap items-center gap-3">{children}</div>
        </section>
    );
}

export default function Playground() {
    const [loading, setLoading] = useState(false);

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
