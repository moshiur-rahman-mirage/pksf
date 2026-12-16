import axios from "axios";
import { tokenStore } from "@/auth/tokenStore";

const client = axios.create({
    baseURL: import.meta.env.VITE_API_URL,
    withCredentials: true
})


client.interceptors.request.use(
    (config) => {
        const token = tokenStore.getAccessToken();
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
    },
    (error) => {
        return Promise.reject(error)
    }
);

export default client