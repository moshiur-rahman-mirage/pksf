import client from "./client";
import { cleanParams } from "./params";

export async function searchProducts(params) {
    const { data } = await client.get("/loan-products", { params: cleanParams(params) });
    return data;
}

export async function getProduct(id) {
    const { data } = await client.get(`/loan-products/${id}`);
    return data;
}

export async function createProduct(body) {
    const { data } = await client.post("/loan-products", body);
    return data;
}

export async function updateProduct(id, body) {
    const { data } = await client.put(`/loan-products/${id}`, body);
    return data;
}

export async function changeProductStatus(id, status) {
    const { data } = await client.patch(`/loan-products/${id}/status`, { status });
    return data;
}

// body: { amount, tenure, startDate? }
export async function previewSchedule(id, body) {
    const { data } = await client.post(`/loan-products/${id}/preview`, body);
    return data;
}
