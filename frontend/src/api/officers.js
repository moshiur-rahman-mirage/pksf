import client from "./client";

function cleanParams(params) {
    return Object.fromEntries(
        Object.entries(params ?? {}).filter(([, v]) => v !== "" && v !== null && v !== undefined)
    );
}

export async function listOfficers(branchId, params) {
    const { data } = await client.get(`/branches/${branchId}/officers`, { params: cleanParams(params) });
    return data;
}

export async function getOfficer(id) {
    const { data } = await client.get(`/officers/${id}`);
    return data;
}

export async function createOfficer(branchId, body) {
    const { data } = await client.post(`/branches/${branchId}/officers`, body);
    return data;
}

export async function updateOfficer(id, body) {
    const { data } = await client.put(`/officers/${id}`, body);
    return data;
}

export async function changeOfficerStatus(id, status) {
    const { data } = await client.patch(`/officers/${id}/status`, { status });
    return data;
}
