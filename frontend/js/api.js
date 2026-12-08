import { API_BASE_URL } from "./config.js";

export class ApiError extends Error {
    constructor(message, status = 0, payload = null) {
        super(message);
        this.name = "ApiError";
        this.status = status;
        this.payload = payload;
    }
}

export async function api(path, options = {}) {
    const {
        method = "GET",
        body,
        auth = true,
        headers = {},
        timeout = 15000
    } = options;

    const token = localStorage.getItem("riderz.accessToken");
    const requestHeaders = {
        Accept: "application/json",
        ...headers
    };

    if (body !== undefined) {
        requestHeaders["Content-Type"] = "application/json";
    }

    if (auth && token) {
        requestHeaders.Authorization = `Bearer ${token}`;
    }

    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), timeout);

    let response;

    try {
        response = await fetch(`${API_BASE_URL}${path}`, {
            method,
            headers: requestHeaders,
            body: body === undefined ? undefined : JSON.stringify(body),
            signal: controller.signal
        });
    } catch (error) {
        if (error.name === "AbortError") {
            throw new ApiError(
                "The request timed out. Please check the backend services and try again."
            );
        }

        throw new ApiError(
            "Unable to connect to Riderz API Gateway. Check that the backend services are running."
        );
    } finally {
        clearTimeout(timeoutId);
    }

    const responseText = await response.text();
    let payload = null;

    if (responseText) {
        try {
            payload = JSON.parse(responseText);
        } catch {
            payload = responseText;
        }
    }

    if (!response.ok) {
        const message =
            payload?.message ||
            payload?.error ||
            (typeof payload === "string" ? payload : null) ||
            `Request failed with status ${response.status}`;

        if (response.status === 401 && auth && token) {
            localStorage.removeItem("riderz.accessToken");
            localStorage.removeItem("riderz.user");
            localStorage.removeItem("riderz.mode");

            window.dispatchEvent(new CustomEvent("riderz:unauthorized"));
        }

        throw new ApiError(message, response.status, payload);
    }

    return payload;
}
