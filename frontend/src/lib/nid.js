// "1234567890123" -> "*********0123". The list never shows more than the last 4 digits.
export function maskNid(nid) {
    if (!nid) return "-";
    const s = String(nid);
    if (s.length <= 4) return s;
    return "*".repeat(s.length - 4) + s.slice(-4);
}
