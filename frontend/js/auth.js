import { api } from "./api.js";
import { API } from "./config.js";

const TOKEN_KEY = "riderz.accessToken";
const USER_KEY = "riderz.user";
const MODE_KEY = "riderz.mode";


export const session = {

    token() {

        return localStorage.getItem(TOKEN_KEY);

    },


    user() {

        try {

            return JSON.parse(
                localStorage.getItem(USER_KEY) || "null"
            );

        } catch {

            return null;

        }

    },


    isAuthenticated() {

        return Boolean(this.token());

    },


    save(loginResponse) {

        if (!loginResponse?.accessToken || !loginResponse?.user) {

            throw new Error("Invalid login response from User Service.");

        }

        localStorage.setItem(
            TOKEN_KEY,
            loginResponse.accessToken
        );

        localStorage.setItem(
            USER_KEY,
            JSON.stringify(loginResponse.user)
        );

    },


    clear() {

        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(USER_KEY);
        localStorage.removeItem(MODE_KEY);

    },


    async register(userData) {

        return api(API.REGISTER, {

            method: "POST",

            auth: false,

            body: {

                email: userData.email,
                phone: userData.phone,
                username: userData.username,
                gender: userData.gender,
                password: userData.password

            }

        });

    },


    async login(email, password) {

        const response = await api(API.LOGIN, {

            method: "POST",

            auth: false,

            body: {

                email,
                password

            }

        });

        this.save(response);

        return response.user;

    },


    async refreshUser() {

        const user = await api(API.CURRENT_USER);

        localStorage.setItem(
            USER_KEY,
            JSON.stringify(user)
        );

        return user;

    },


    async getRiderProfile() {

        return api(API.RIDER_PROFILE);

    },


    async updateRiderProfile(profileData) {

        return api(API.RIDER_PROFILE, {

            method: "PUT",

            body: {

                demoIdentityNumber: profileData.demoIdentityNumber || null,

                vehicleName: profileData.vehicleName,

                seatingCapacity: Number(profileData.seatingCapacity),

                amenities: profileData.amenities || [],

                fixedPickupLocation: profileData.fixedPickupLocation || ""

            }

        });

    }

};
