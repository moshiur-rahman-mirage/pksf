import client from "@/api/client"

function cleanParams(params) {
    return Object.fromEntries(
        Object.entries(params ?? {}).filter(([, v]) => v !== "" && v !== null && v !== undefined)
    );
}

export async function listBranches(poId, params) {
    const { data } = await client.get(`/pos/${poId}/branches`, { params: cleanParams(params) });
    return data;
}

export async function getBranch(id) {
    const { data } = await client.get(`/branches/${id}`);
    return data;
}

export async function createBranch(poId, body) {
    const { data } = await client.post(`/pos/${poId}/branches`, body);
    return data;
}

export async function updateBranch(id, body) {
    const { data } = await client.put(`/branches/${id}`, body);
    return data;
}