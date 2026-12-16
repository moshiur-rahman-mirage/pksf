import Badge from "./Badge";
import { statusColor } from "@/lib/status";

export default function StatusBadge({ status }) {
    if (!status) return null;
    return <Badge color={statusColor(status)}>{status}</Badge>;
}
