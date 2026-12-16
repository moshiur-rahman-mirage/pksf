// Money arrives from the backend as a decimal string ("12000.00") or number.
export function formatMoney(value) {
    if (value === null || value === undefined || value === "") return "-";

    const raw = typeof value === "number" ? value.toFixed(2) : String(value).trim();
    if (!/^-?\d+(\.\d+)?$/.test(raw)) return "-";

    // exactly 2 decimals: pad short ones, let toFixed round long ones
    let [whole, decimals = ""] = raw.split(".");
    if (decimals.length > 2) [whole, decimals] = Number(raw).toFixed(2).split(".");
    decimals = decimals.padEnd(2, "0");

    const negative = whole.startsWith("-");
    const digits = negative ? whole.slice(1) : whole;
    const grouped = digits.replace(/\B(?=(\d{3})+(?!\d))/g, ",");

    return `${negative ? "-" : ""}৳${grouped}.${decimals}`;
}

const MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];

// "2026-12-16" -> "16 Dec 2026" (split by hand: new Date() reads date-only strings as UTC)
export function formatDate(value) {
    if (!value) return "-";

    const dateOnly = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
    if (dateOnly) {
        const [, y, m, d] = dateOnly;
        return `${Number(d)} ${MONTHS[Number(m) - 1]} ${y}`;
    }

    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return "-";
    return `${date.getDate()} ${MONTHS[date.getMonth()]} ${date.getFullYear()}`;
}
