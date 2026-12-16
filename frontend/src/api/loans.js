import client from "./client";
import { cleanParams } from "./params";

export async function searchLoans(params) {
    const { data } = await client.get("/loans", { params: cleanParams(params) });
    return data;
}

export async function getLoan(id) {
    const { data } = await client.get(`/loans/${id}`);
    return data;
}

export async function getLoanSchedule(id) {
    const { data } = await client.get(`/loans/${id}/schedule`);
    return data;
}

export async function getLoanHistory(id) {
    const { data } = await client.get(`/loans/${id}/history`);
    return data;
}

export async function createLoan(body) {
    const { data } = await client.post("/loans", body);
    return data;
}

export async function updateLoan(id, body) {
    const { data } = await client.put(`/loans/${id}`, body);
    return data;
}

export async function submitLoan(id) {
    const { data } = await client.post(`/loans/${id}/submit`);
    return data;
}

// body: { approvedAmount? }
export async function approveLoan(id, body = {}) {
    const { data } = await client.post(`/loans/${id}/approve`, body);
    return data;
}

export async function rejectLoan(id, reason) {
    const { data } = await client.post(`/loans/${id}/reject`, { reason });
    return data;
}

export async function returnLoan(id, reason) {
    const { data } = await client.post(`/loans/${id}/return`, { reason });
    return data;
}

// body: { method, reference?, date? }
export async function disburseLoan(id, body) {
    const { data } = await client.post(`/loans/${id}/disburse`, body);
    return data;
}
