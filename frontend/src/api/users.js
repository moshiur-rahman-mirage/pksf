import client from "./client";
import { cleanParams } from "./params";

export async function listUsers(params) {
    const { data } = await client.get("/users", { params: cleanParams(params) });
    return data;
}

export async function createUser(body) {
    const { data } = await client.post("/users", body);
    return data;
}

export async function updateUser(id, body) {
    const { data } = await client.patch(`/users/${id}`, body);
    return data;
}

export async function changeUserPassword(id, newPassword) {
    await client.put(`/users/${id}/password`, { newPassword });
}

export async function disableUser(id) {
    await client.delete(`/users/${id}`);
}
