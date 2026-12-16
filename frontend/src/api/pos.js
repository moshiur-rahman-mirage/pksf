import client from "./client";

function cleanParams(params) {
    return Object.fromEntries(
        Object.entries(params ?? {}).filter(([, v]) => v !== "" && v !== null && v !== undefined)
    );
}

export async function searchPos(params) {
    const { data } = await client.get("/pos", { params: cleanParams(params) });
    return data;
}

export async function getPo(id) {
    const { data } = await client.get(`/pos/${id}`);
    return data;
}

export async function createPo(body) {
    const { data } = await client.post("/pos", body);
    return data;
}

export async function updatePo(id, body) {
    const { data } = await client.put(`/pos/${id}`, body);
    return data;
}

export async function changePoStatus(id, status) {
    const { data } = await client.patch(`/pos/${id}/status`, { status });
    return data;
}
