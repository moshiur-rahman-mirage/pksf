import client from "./client";
import { cleanParams } from "./params";

export async function searchMembers(params) {
    const { data } = await client.get("/members", { params: cleanParams(params) });
    return data;
}

export async function getMember(id) {
    const { data } = await client.get(`/members/${id}`);
    return data;
}

export async function createMember(body) {
    const { data } = await client.post("/members", body);
    return data;
}

export async function updateMember(id, body) {
    const { data } = await client.put(`/members/${id}`, body);
    return data;
}

export async function changeMemberStatus(id, status) {
    const { data } = await client.patch(`/members/${id}/status`, { status });
    return data;
}
