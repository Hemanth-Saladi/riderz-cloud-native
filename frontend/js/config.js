// Local development uses the separately running API Gateway.
// Docker frontend uses Nginx to proxy /api to the API Gateway.
const localDevelopmentPorts = ["5500", "5173"];

export const API_BASE_URL =
    localDevelopmentPorts.includes(window.location.port)
        ? "http://localhost:8080"
        : "";

        
export const API = Object.freeze({
    // User Service
    REGISTER: "/api/users/register",
    LOGIN: "/api/users/login",
    CURRENT_USER: "/api/users/me",
    RIDER_PROFILE: "/api/users/rider-profile",
    AMENITIES: "/api/users/amenities",

    // Ride Service
    RIDES: "/api/rides",
    MY_RIDES: "/api/rides/my-rides",
    RIDE_BY_ID: id => `/api/rides/${encodeURIComponent(id)}`,
    UPDATE_RIDE: id => `/api/rides/${encodeURIComponent(id)}`,
    PUBLISH_RIDE: id => `/api/rides/${encodeURIComponent(id)}/publish`,
    CANCEL_RIDE: id => `/api/rides/${encodeURIComponent(id)}/cancel`,
    START_RIDE: id => `/api/rides/${encodeURIComponent(id)}/start`,
    COMPLETE_RIDE: id => `/api/rides/${encodeURIComponent(id)}/complete`,

    // Notification Service
    NOTIFICATIONS: "/api/notifications",
    NOTIFICATION_READ: id =>
        `/api/notifications/${encodeURIComponent(id)}/read`,
    NOTIFICATIONS_READ_ALL: "/api/notifications/read-all",

    // Ride Search Service
    SEARCH_RIDES: "/api/rides/search",

    // Booking Service
    BOOKINGS: "/api/bookings",
    MY_BOOKINGS: "/api/bookings/my-bookings",
    BOOKING_BY_ID: id => `/api/bookings/${encodeURIComponent(id)}`,
    BOOKING_PAYMENT_DETAILS: id =>
        `/api/bookings/${encodeURIComponent(id)}/payment-details`,
    CANCEL_BOOKING: id => `/api/bookings/${encodeURIComponent(id)}/cancel`,
    RIDER_BOOKINGS: rideId =>
        `/api/bookings/rider/rides/${encodeURIComponent(rideId)}`,
    PAYMENT_RECEIVED: (rideId, bookingId) =>
        `/api/bookings/rider/rides/${encodeURIComponent(rideId)}/bookings/${encodeURIComponent(bookingId)}/payment-received`,

    // Payment Service
    PAYMENTS: "/api/payments",
    MY_PAYMENTS: "/api/payments/my-payments",
    PAYMENT_BY_ID: id => `/api/payments/${encodeURIComponent(id)}`
});
