import client from "./client";

export async function getRepayments(loanId) {
    const { data } = await client.get(`/loans/${loanId}/repayments`);
    return data;
}

export async function getDue(loanId) {
    const { data } = await client.get(`/loans/${loanId}/due`);
    return data;
}

// idempotencyKey: one fresh UUID per form submit. The server stores at most one payment per key.
export async function recordRepayment(loanId, body, idempotencyKey) {
    const { data } = await client.post(`/loans/${loanId}/repayments`, body, {
        headers: { "Idempotency-Key": idempotencyKey },
    });
    return data;
}

export async function reverseRepayment(id, reason) {
    const { data } = await client.post(`/repayments/${id}/reverse`, { reason });
    return data;
}
