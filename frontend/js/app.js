import { api, ApiError } from "./api.js";
import { API } from "./config.js";
import { session } from "./auth.js";

const view = document.getElementById("view");
const topActions = document.getElementById("topActions");
const topnav = document.getElementById("topnav");
const toastElement = document.getElementById("toast");

let currentMode = "traveler";
let landingMode = "traveler";
let toastTimer;
let checkoutTimer = null;


function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, character => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[character]);
}


function showToast(message) {

    toastElement.textContent = message;
    toastElement.classList.add("show");

    clearTimeout(toastTimer);

    toastTimer = setTimeout(() => {
        toastElement.classList.remove("show");
    }, 3500);

}



function setTheme(mode) {

    const theme = mode === "rider" ? "rider" : "traveler";

    document.body.dataset.theme = theme;

}



function setNavigation() {
    if (session.isAuthenticated()) {
        const user = session.user();
        const username = user?.username || "User";
        const initial = username.charAt(0).toUpperCase();
        

        topnav.className = "topnav logged-nav";

        topnav.innerHTML = `
            <div class="nav-workspace-switch" aria-label="Choose workspace">
                <button type="button" data-mode="traveler"
                    class="${currentMode === "traveler" ? "active" : ""}">
                    Traveler
                </button>
                <button type="button" data-mode="rider"
                    class="${currentMode === "rider" ? "active" : ""}">
                    Rider
                </button>
            </div>

            <a href="#" data-nav="rides">
                ${currentMode === "rider" ? "My rides" : "Find rides"}
            </a>

            <a href="#" data-nav="bookings">My bookings</a>
        `;

        topActions.innerHTML = `
            <div class="user-menu">

                <button type="button"
                        class="user-menu-trigger"
                        data-action="toggleUserMenu"
                        aria-expanded="false"
                        aria-haspopup="true">
                    <span class="account-avatar">
                        ${escapeHTML(initial)}
                    </span>
                    <span class="account-info">
                        <strong>${escapeHTML(username)}</strong>
                        <small>${currentMode === "rider" ? "Rider" : "Traveler"}</small>
                    </span>
                    <span class="dropdown-arrow">▾</span>
                </button>

                <div class="user-dropdown" id="userDropdown" hidden>
                    <button type="button" data-nav="accountProfile">
                        <span>👤</span> Account Profile
                    </button>

                    <button type="button" data-nav="vehicleProfile">
                        <span>🚗</span> Vehicle Profile
                    </button>

                    <div class="dropdown-divider"></div>

                    <button type="button"
                            class="logout-option"
                            data-action="logout">
                        <span>↪</span> Logout
                    </button>
                </div>
            </div>
        `;


    } else {
        topnav.className = "topnav";

        topnav.innerHTML = `
            <a href="#how">How it works</a>
        `;

        topActions.innerHTML = `
            <button class="btn btn-quiet" data-action="login">
                Log in
            </button>

            <button class="btn btn-primary" data-action="register">
                Get started ↗
            </button>
        `;
    }
}



function landingPage() {
    setNavigation();
    setTheme("traveler");

    view.innerHTML = `
        <section class="hero hero-public">
            <div>
                <div class="eyebrow">A SMARTER WAY TO TRAVEL TOGETHER</div>
                <h1>Good trips.<br><em>Better together.</em></h1>
                <p>
                    Find people heading your way, share the journey
                    and make every seat count. Simple ride sharing
                    built around real people and better journeys.
                </p>
                <div class="trust-row">
                    <span>✓ <strong>One account</strong> for every journey</span>
                    <span>✓ <strong>Simple</strong> seat booking</span>
                </div>
            </div>
            <div class="hero-visual">
                <div class="road"></div>
                <img class="hero-car"
                     src="./assets/vehicles/hero-unauthenticated.webp"
                     alt="Two Riderz vehicles sharing the road">
            </div>
        </section>

        <section class="section public-search-section">
            <div class="section-heading">
                <div class="eyebrow">FIND YOUR JOURNEY</div>
                <h2>Where would you like to go?</h2>
                <p>Search by route, or leave the locations blank to browse all available rides.</p>
            </div>
            <section class="panel public-search-panel">
                <form id="searchForm">
                    <div class="search-grid">
                        <div class="field">
                            <label for="source">From</label>
                            <input id="source" name="source" placeholder="Any starting point">
                        </div>
                        <div class="field">
                            <label for="destination">To</label>
                            <input id="destination" name="destination" placeholder="Any destination">
                        </div>
                        <div class="field">
                            <label for="date">Travel date</label>
                            <input id="date" name="date" type="date">
                        </div>
                        <div class="field">
                            <label for="seats">Seats needed</label>
                            <select id="seats" name="seats">
                                <option value="1">1 seat</option>
                                <option value="2">2 seats</option>
                                <option value="3">3 seats</option>
                                <option value="4">4 seats</option>
                                <option value="5">5 seats</option>
                                <option value="6">6 seats</option>
                            </select>
                        </div>
                        <div class="field">
                            <label for="maxFare">Maximum fare (₹)</label>
                            <input id="maxFare" name="maxFare" type="number" min="0.01" placeholder="No limit">
                        </div>
                        <button class="btn btn-primary" type="submit">Search rides ↗</button>
                    </div>
                </form>
            </section>
            <div id="rideResults" class="ride-list public-ride-results">
                <div class="panel empty-state">
                    <strong>Ready when you are</strong>
                    Search by route or browse all published rides.
                </div>
            </div>
        </section>

        <section class="section" id="how">

            <div class="section-heading">

                <div class="eyebrow">
                    MADE FOR THE JOURNEY
                </div>

                <h2>Your road. Your ride. Your choice.</h2>

                <p>
                    Travel as a passenger or share your own ride.
                    Switch experiences whenever you need,
                    using the same Riderz account.
                </p>

            </div>


            <div class="feature-grid">

                <article class="feature">

                    <div class="feature-icon">⌕</div>

                    <h3>Find your ride</h3>

                    <p>
                        Search published rides by route,
                        date and available seats.
                    </p>

                </article>


                <article class="feature">

                    <div class="feature-icon">▦</div>

                    <h3>Choose your seat</h3>

                    <p>
                        Review available vehicle seating
                        and prices before booking.
                    </p>

                </article>


                <article class="feature">

                    <div class="feature-icon">↗</div>

                    <h3>Share your journey</h3>

                    <p>
                        Complete your vehicle profile,
                        publish rides and manage trips.
                    </p>

                </article>

            </div>

        </section>


        <section class="section landing-workspaces" id="workspaces">

            <div class="section-heading">
                <div class="eyebrow">ONE ACCOUNT. TWO EXPERIENCES.</div>
                <h2>More than one way to share the road.</h2>
                <p>
                    Whether you're looking for a seat or offering one,
                    Riderz makes the journey simpler.
                </p>
            </div>

            <div class="workspace-feature-grid">

                <article class="workspace-feature traveler-feature">
                    <div class="workspace-feature-icon">⌕</div>
                    <div class="eyebrow">FOR TRAVELERS</div>
                    <h3>Find your next journey.</h3>
                    <p>
                        Discover available rides, compare fares,
                        choose your seats and keep track of your bookings.
                    </p>
                    <ul>
                        <li>Search rides by route and date</li>
                        <li>Choose seats with live availability</li>
                        <li>Manage bookings and payment status</li>
                    </ul>
                    <button class="btn btn-primary"
                            data-landing-mode="traveler"
                            data-action="register">
                        Start travelling ↗
                    </button>
                </article>

                <article class="workspace-feature rider-feature">
                    <div class="workspace-feature-icon">🚗</div>
                    <div class="eyebrow">FOR RIDERS</div>
                    <h3>Make every seat count.</h3>
                    <p>
                        Share your journey, publish available seats
                        and manage the passengers travelling with you.
                    </p>
                    <ul>
                        <li>Set up your vehicle profile</li>
                        <li>Publish and manage rides</li>
                        <li>Track passengers and trip status</li>
                    </ul>
                    <button class="btn btn-dark"
                            data-landing-mode="rider"
                            data-action="register">
                        Offer a ride ↗
                    </button>
                </article>

            </div>

        </section>

    `;
    bindRideSearch();
}


function authenticationPage(mode) {

    const isRegister = mode === "register";

    setNavigation();

    view.innerHTML = `

        <section class="auth-wrap">

            <aside class="auth-aside">

                <div class="eyebrow" style="color:#80aaff">
                    WELCOME TO RIDERZ
                </div>

                <h2>
                    ${isRegister
                        ? "Your next journey starts here."
                        : "Good to have you back."}
                </h2>

                <p>
                    ${isRegister
                        ? "Create one account. Travel as a passenger today and become a Rider whenever you're ready."
                        : "Sign in to discover rides, manage bookings or share a journey of your own."}
                </p>

            </aside>


            <div class="auth-panel">

                <form class="auth-card" id="authForm"
                        data-auth-mode="${mode}">

                    <h1>
                        ${isRegister
                            ? "Create your account"
                            : "Welcome back"}
                    </h1>

                    <div class="subtext">
                        ${isRegister
                            ? "It takes just a moment to get started."
                            : "Enter your details to continue to Riderz."}
                    </div>


                    ${isRegister ? `

                        <div class="form-grid">

                            <div class="field">

                                <label for="username">
                                    Username
                                </label>

                                <input
                                    id="username"
                                    name="username"
                                    minlength="3"
                                    maxlength="30"
                                    required
                                    placeholder="Your name"
                                >

                            </div>


                            <div class="field">

                                <label for="phone">
                                    Phone number
                                </label>

                                <input
                                    id="phone"
                                    name="phone"
                                    inputmode="numeric"
                                    pattern="[0-9]{10,15}"
                                    required
                                    placeholder="10–15 digits"
                                >

                            </div>

                        </div>


                        <div class="field">

                            <label for="gender">
                                Gender
                            </label>

                            <select id="gender" name="gender" required>

                                <option value="">Select</option>
                                <option value="Male">Male</option>
                                <option value="Female">Female</option>
                                <option value="Other">Other</option>
                                <option value="Prefer not to say">
                                    Prefer not to say
                                </option>

                            </select>

                        </div>

                    ` : ""}


                    <div class="field">

                        <label for="email">
                            Email address
                        </label>

                        <input
                            id="email"
                            name="email"
                            type="email"
                            required
                            autocomplete="email"
                            placeholder="you@example.com"
                        >

                    </div>


                    
<div class="field password-field">

    <label for="password">Password</label>

    <div class="password-input-wrap">
        <input
            id="password"
            name="password"
            type="password"
            minlength="8"
            required
            autocomplete="${isRegister
                ? "new-password"
                : "current-password"}"
            placeholder="At least 8 characters"
        >

        <button
            type="button"
            class="password-toggle"
            data-action="togglePassword"
            aria-label="Show password"
            aria-pressed="false">
            <span class="password-eye">◉</span>
        </button>
    </div>

</div>



                    <div class="form-error" id="authError"></div>


                    <button class="btn btn-primary btn-block"
                            type="submit">

                        ${isRegister
                            ? "Create account ↗"
                            : "Log in ↗"}

                    </button>


                    <div class="auth-switch">

                        ${isRegister
                            ? "Already registered?"
                            : "New to Riderz?"}

                        <button
                            class="link-button"
                            type="button"
                            data-action="${isRegister
                                ? "login"
                                : "register"}">

                            ${isRegister
                                ? "Log in"
                                : "Create an account"}

                        </button>

                    </div>

                </form>

            </div>

        </section>

    `;

}




async function enterApplication(mode = "traveler") {
    try {
        await session.refreshUser();

        currentMode = mode === "rider" ? "rider" : "traveler";
        landingMode = currentMode;

        localStorage.setItem("riderz.mode", currentMode);
        setTheme(currentMode);

        if (currentMode === "rider") {
            try {
                const profile = await session.getRiderProfile();

                if (!profile.profileCompleted) {
                    return riderProfilePage(profile);
                }
            } catch (error) {
                return riderProfilePage(null);
            }
        }

        return dashboardPage();

    } catch (error) {
        session.clear();

        currentMode = "traveler";
        landingMode = "traveler";

        landingPage();

        showToast("Your session has expired. Please log in again.");
    }
}




async function dashboardPage() {

    setNavigation();

    const user = session.user();

    const isRider = currentMode === "rider";

    let profile = null;
    let heroCapacity = 5;
    let heroImage = "./assets/vehicles/hero-unauthenticated.webp";

    try {
        const savedVehicleProfile = await session.getRiderProfile();
        if ([5, 7].includes(Number(savedVehicleProfile?.seatingCapacity))) {
            heroCapacity = Number(savedVehicleProfile.seatingCapacity);
        }
    } catch {
        // A Traveler without a vehicle profile uses the 5-seater reference image.
    }

    if (isRider) {

        try {

            profile = await session.getRiderProfile();

        } catch {

            return riderProfilePage(null);

        }

        if (!profile.profileCompleted) {

            return riderProfilePage(profile);

        }

        heroImage = `./assets/vehicles/Hero-${heroCapacity}.webp`;

        if ([5, 7].includes(Number(profile.seatingCapacity))) {
            heroCapacity = Number(profile.seatingCapacity);
        }

    }


    view.innerHTML = `
        <section class="hero hero-authenticated">
            <div>
                <div class="eyebrow">${isRider ? "RIDER WORKSPACE" : "TRAVELER WORKSPACE"}</div>
                <h1>Welcome, ${escapeHTML(user?.username || "User")}.<br>
                    <em>${isRider ? "Where would you like to ride today?" : "Where would you like to travel today?"}</em>
                </h1>
                <p>${isRider
                    ? "Your next shared journey starts here. Manage your rides and passengers below."
                    : "Find your next journey. Search available rides and manage your bookings below."}</p>
            </div>
            <div class="hero-visual">
                <div class="road"></div>
                <img class="hero-car"
                     src="${heroImage}"
                     onerror="this.onerror=null;this.src='./assets/vehicles/vehicle-front-three-quarter.webp';"
                     alt="${isRider ? `${heroCapacity}-seater Riderz vehicle` : 'Riderz vehicles sharing the road'}">
            </div>
        </section>

        <section class="app-shell">

            <div class="app-head">

                <div>

                    <div class="eyebrow">
                        ${isRider
                            ? "RIDER WORKSPACE"
                            : "TRAVELER WORKSPACE"}
                    </div>

                    <h1>
                        ${isRider
                            ? `Welcome, ${escapeHTML(user?.username || "Rider")}`
                            : `Where to next, ${escapeHTML(user?.username || "Traveler")}?`}
                    </h1>

                    <p>
                        ${isRider
                            ? "Manage your rides and the people travelling with you."
                            : "Find a ride that fits your route and your plans."}
                    </p>

                </div>


                <div class="mode-switch">

                    <button
                        data-mode="traveler"
                        class="${!isRider ? "active" : ""}">
                        Traveler
                    </button>

                    <button
                        data-mode="rider"
                        class="${isRider ? "active" : ""}">
                        Rider
                    </button>

                </div>

            </div>


            ${isRider
                ? riderDashboardContent(profile)
                : travelerDashboardContent()}

        </section>

    `;


    if (isRider) {

        loadMyRides();

    } else {

        bindRideSearch();
        loadPendingCheckoutSummary();
        loadUpcomingConfirmedBookings();

    }

}


function travelerDashboardContent() {

    return `

        <div class="dashboard-grid">

            <section class="panel">

                <h2>Find your next ride</h2>

                <form id="searchForm">

                    <div class="search-grid">

                        <div class="field">

                            <label for="source">From</label>

                            <input
                                id="source"
                                name="source"
                                placeholder="Any starting point"
                            >

                        </div>


                        <div class="field">

                            <label for="destination">To</label>

                            <input
                                id="destination"
                                name="destination"
                                placeholder="Any destination"
                            >

                        </div>


                        <div class="field">

                            <label for="date">Travel date</label>

                            <input
                                id="date"
                                name="date"
                                type="date"
                            >

                        </div>


                        <div class="field">

                            <label for="seats">Seats needed</label>

                            <select id="seats" name="seats">

                                <option value="1">1 seat</option>
                                <option value="2">2 seats</option>
                                <option value="3">3 seats</option>
                                <option value="4">4 seats</option>
                                <option value="5">5 seats</option>
                                <option value="6">6 seats</option>

                            </select>

                        </div>


                        <div class="field">

                            <label for="maxFare">
                                Maximum fare (₹)
                            </label>

                            <input
                                id="maxFare"
                                name="maxFare"
                                type="number"
                                min="0.01"
                                step="0.01"
                                placeholder="No limit"
                            >

                        </div>


                        <button class="btn btn-primary"
                                type="submit">
                            Search rides ↗
                        </button>

                    </div>

                </form>

            </section>


            <aside class="panel">

                <h2>Your journeys</h2>

                <p class="muted" style="font-size:13px;line-height:1.7">

                    View your existing bookings and payment details.

                </p>

                <div id="pendingCheckoutSummary"></div>
                <div id="upcomingBookingsSummary"></div>

                <button class="btn btn-outline btn-block"
                        data-action="bookings">

                    View my bookings

                </button>

            </aside>

        </div>


        <section style="margin-top:25px">

            <div class="app-head">

                <div>

                    <h2 style="font:700 19px Manrope;margin:0">
                        Available rides
                    </h2>

                    <p>
                        Search to discover published rides.
                    </p>

                </div>

            </div>


            <div id="rideResults" class="ride-list">

                <div class="panel empty-state">

                    <strong>Ready when you are</strong>

                    Enter your route above to discover rides.

                </div>

            </div>

        </section>

    `;

}


function riderDashboardContent(profile) {

    return `

        <div class="dashboard-grid">

            <section class="panel">

                <div style="display:flex;justify-content:space-between;align-items:center;gap:12px">

                    <div>

                        <div class="pill">
                            Profile complete
                        </div>

                        <h2 style="margin:12px 0 5px">

                            ${escapeHTML(profile.vehicleName)}

                        </h2>

                        <div class="muted" style="font-size:13px">

                            ${escapeHTML(profile.fixedPickupLocation || "Pickup location not set")}

                            · ${profile.seatingCapacity} seats

                        </div>

                    </div>


                    <img
                        src="./assets/vehicles/${profile.seatingCapacity === 7 ? "vehicle-7-seat-interior.webp" : "vehicle-5-seat-interior.webp"}"
                        alt="${profile.seatingCapacity}-seat vehicle interior"
                        style="width:145px;max-width:35%;object-fit:contain"
                    >

                </div>


                <div style="display:flex;gap:10px;margin-top:20px;flex-wrap:wrap">

                    <button class="btn btn-primary"
                            data-action="createRide">
                        Create a ride
                    </button>

                    <button class="btn btn-outline"
                            data-action="editProfile">
                        Edit vehicle profile
                    </button>

                </div>

            </section>


            <aside class="panel">
    <h2>Rider essentials</h2>

    <div id="riderEssentialsContent">
        <p class="muted" style="font-size:13px;line-height:1.7">
            Loading your upcoming rides...
        </p>
    </div>

    <button class="btn btn-outline btn-block"
            data-action="refreshRides">
        Refresh my rides
    </button>
</aside>

        </div>


        <section style="margin-top:25px">

            <h2 style="font:700 19px Manrope">
                Your rides
            </h2>

            <div id="myRideResults" class="ride-list">

                <div class="panel empty-state">
                    Loading your rides...
                </div>

            </div>

        </section>

    `;

}


function renderRideCard(ride) {
    const rideId = ride.rideId || ride.id;
    const options = Array.isArray(ride.availableSeatOptions) ? ride.availableSeatOptions : [];
    const optionMap = new Map(options.map(seat => [seat.seatId, seat]));
    const states = Array.isArray(ride.seatStates) ? ride.seatStates : [];
    const stateMap = new Map(states.map(seat => [seat.seatId, seat]));
    const isSevenSeater =
        Number(ride.vehicleSeatingCapacity || ride.seatingCapacity) === 7 ||
        options.some(seat => ["P5", "P6"].includes(seat.seatId));
    const seatPositions = isSevenSeater
        ? { P1: "front-passenger", P2: "middle-left", P3: "middle-center",
            P4: "middle-right", P5: "rear-left", P6: "rear-right" }
        : { P1: "front-passenger", P2: "middle-left",
            P3: "middle-center", P4: "middle-right" };

    const seatButtons = Object.entries(seatPositions).map(([seatId, position]) => {
        const state = stateMap.get(seatId);
        const option = optionMap.get(seatId);
        const status = String(state?.status || (option ? "AVAILABLE" : "BOOKED")).toUpperCase();
        const price = Number(option?.price ?? state?.price ?? 0);
        const available = status === "AVAILABLE" && Boolean(option);
        const stateClass = status === "HELD" ? "held"
            : status === "BOOKED" ? "booked"
            : available ? "available" : "booked";
        const label = status === "HELD" ? "Held"
            : status === "BOOKED" ? "Booked"
            : available ? `₹${price}` : "Unavailable";

        return `
            <label class="image-seat ${position} ${stateClass}"
                   title="${seatId} · ${escapeHTML(status)}">
                <input type="checkbox" name="seatChoice" value="${seatId}"
                       data-price="${price}" ${available ? "" : "disabled"}>
                <span class="image-seat-label">
                    <strong>${seatId}</strong>
                    <small>${escapeHTML(label)}</small>
                </span>
            </label>
        `;
    }).join("");

    const minimumFare = options.length
        ? Math.min(...options.map(seat => Number(seat.price)))
        : null;
    const departure = ride.departureTime
        ? new Date(ride.departureTime).toLocaleString()
        : "Departure time unavailable";

    return `
        <article class="ride-card ride-card-selectable"
                 data-ride-card data-ride-id="${escapeHTML(rideId)}">
            <div class="ride-card-heading">
                <div>
                    <div class="ride-route">
                        ${escapeHTML(ride.pickupLocation)}
                        <span class="route-line"></span>
                        ${escapeHTML(ride.dropLocation)}
                    </div>
                    <div class="ride-meta">
                        <span>◷ ${escapeHTML(departure)}</span>
                        <span>▣ ${escapeHTML(ride.availableSeats ?? options.length)} seats available</span>
                        <span>${escapeHTML(ride.vehicleName || "Vehicle")}</span>
                    </div>
                </div>
                <div class="ride-price">
                    ${minimumFare !== null ? `From ₹${minimumFare}` : "Unavailable"}
                    <small>Per passenger</small>
                </div>
            </div>

            <button class="ride-details-toggle"
                    type="button"
                    data-action="toggleRideDetails"
                    aria-expanded="false">
                Choose seats and view details
                <span aria-hidden="true">⌄</span>
            </button>

            <div class="seat-picker" hidden>
                <div class="seat-picker-heading">
                    <div>
                        <strong>Choose your seats</strong>
                        <p>Select one or more available passenger seats</p>
                    </div>
                    <div class="seat-legend">
                        <span><i class="legend-dot free"></i> Available</span>
                        <span><i class="legend-dot chosen"></i> Selected</span>
                        <span><i class="legend-dot held"></i> Held</span>
                        <span><i class="legend-dot taken"></i> Booked</span>
                    </div>
                </div>

                <div class="car-image-layout ${isSevenSeater ? "seats-7" : "seats-5"}">
                    ${seatButtons}
                </div>

                <div class="selected-seat-summary">
                    <div><small>Selected seats</small><strong data-selected-seats>None</strong></div>
                    <div><small>Total fare</small><strong data-selected-fare>₹0</strong></div>
                </div>
            </div>

            <div class="booking-fields" hidden>
                <div class="field">
                    <label>Pickup location</label>
                    <input name="pickupLocation" maxlength="500" required
                           placeholder="Where should the Rider pick you up?">
                </div>
                <button class="btn btn-primary" type="button"
                        data-action="bookSelectedSeats" disabled>
                    Select seats to continue
                </button>
                <p class="booking-note">Your selected seats will be held for 2 minutes after the booking hold is created.</p>
            </div>
        </article>
    `;
}

function bindRideSearch() {
    const form = document.getElementById("searchForm");
    const results = document.getElementById("rideResults");
    if (!form || !results) return;

    form.addEventListener("submit", async event => {
        event.preventDefault();
        const data = new FormData(form);
        const source = String(data.get("source") || "").trim();
        const destination = String(data.get("destination") || "").trim();
        const params = new URLSearchParams({
            seats: String(data.get("seats") || "1")
        });
        if (source) params.set("source", source);
        if (destination) params.set("destination", destination);
        if (data.get("date")) params.set("date", data.get("date"));
        if (data.get("maxFare")) params.set("maxFare", data.get("maxFare"));

        results.innerHTML = `<div class="panel empty-state">Searching available rides...</div>`;
        try {
            const response = await api(`${API.SEARCH_RIDES}?${params.toString()}`, { auth: false });
            const rides = Array.isArray(response) ? response
                : Array.isArray(response?.value) ? response.value
                : Array.isArray(response?.content) ? response.content : [];
            results.innerHTML = rides.length
                ? rides.map(renderRideCard).join("")
                : `<div class="panel empty-state"><strong>No matching rides found</strong>Try another route or travel date.</div>`;
        } catch (error) {
            results.innerHTML = `<div class="panel empty-state"><strong>Search failed</strong>${escapeHTML(error.message)}</div>`;
        }
    });

    results.addEventListener("change", event => {
        if (event.target.matches('input[name="seatChoice"]')) {
            updateSeatSelection(event.target.closest("[data-ride-card]"));
        }
    });
    results.addEventListener("input", event => {
        if (event.target.matches('[name="pickupLocation"]')) {
            updateSeatSelection(event.target.closest("[data-ride-card]"));
        }
    });

    results.addEventListener("click", async event => {

        const toggle = event.target.closest(
            '[data-action="toggleRideDetails"]'
        );

        if (toggle) {
            const card = toggle.closest("[data-ride-card]");
            const isExpanded = toggle.getAttribute("aria-expanded") === "true";

            // Collapse all other ride cards.
            results.querySelectorAll("[data-ride-card]").forEach(otherCard => {
                otherCard.querySelector(".seat-picker").hidden = true;
                otherCard.querySelector(".booking-fields").hidden = true;

                const otherToggle = otherCard.querySelector(
                    '[data-action="toggleRideDetails"]'
                );

                otherToggle.setAttribute("aria-expanded", "false");
                otherToggle.innerHTML =
                    'Choose seats and view details <span aria-hidden="true">⌄</span>';
            });

            if (!isExpanded) {
                card.querySelector(".seat-picker").hidden = false;
                card.querySelector(".booking-fields").hidden = false;

                toggle.setAttribute("aria-expanded", "true");
                toggle.innerHTML =
                    'Hide details <span aria-hidden="true">⌃</span>';
            }

            return;
        }

        const button = event.target.closest(
            '[data-action="bookSelectedSeats"]'
        );

        if (!button) return;
        if (!session.isAuthenticated()) {
            showToast("Please log in before booking.");
            return authenticationPage("login");
        }

        const card = button.closest("[data-ride-card]");
        const seatIds = [...card.querySelectorAll('input[name="seatChoice"]:checked')]
            .map(input => input.value);
        const pickupLocation = card.querySelector('[name="pickupLocation"]').value.trim();
        if (!seatIds.length || !pickupLocation) {
            showToast("Select seats and enter your pickup location.");
            return;
        }

        button.disabled = true;
        button.textContent = "Creating seat hold...";
        try {
            const booking = await api(API.BOOKINGS, {
                method: "POST",
                body: { rideId: card.dataset.rideId, seatIds, pickupLocation }
            });
            const bookingId = booking?.id || booking?.bookingId;
            if (!bookingId) throw new Error("Booking was created but no booking reference was returned.");
            await showCheckout(bookingId);
        } catch (error) {
            showToast(error.message);
            button.disabled = false;
            button.textContent = "Try again";
        }
    });
}

function updateSeatSelection(card) {
    if (!card) return;
    const selected = [...card.querySelectorAll('input[name="seatChoice"]:checked')];
    const seatIds = selected.map(input => input.value);
    const total = selected.reduce((sum, input) => sum + Number(input.dataset.price || 0), 0);
    const pickup = card.querySelector('[name="pickupLocation"]').value.trim();

    card.querySelector("[data-selected-seats]").textContent = seatIds.length ? seatIds.join(", ") : "None";
    card.querySelector("[data-selected-fare]").textContent = `₹${total.toFixed(2)}`;

    const button = card.querySelector('[data-action="bookSelectedSeats"]');
    const canBook = seatIds.length > 0 && pickup.length > 0;
    button.disabled = !canBook;
    button.textContent = canBook
        ? `Continue with ${seatIds.length} seat${seatIds.length > 1 ? "s" : ""}`
        : "Select seats to continue";
}

function renderRiderEssentials(rides) {
    const target = document.getElementById("riderEssentialsContent");

    if (!target) return;

    const upcoming = rides
        .filter(ride =>
            ["DRAFT", "PUBLISHED", "ACTIVE"].includes(ride.status)
        )
        .sort((a, b) =>
            new Date(a.departureTime) - new Date(b.departureTime)
        );

    if (!upcoming.length) {
        target.innerHTML = `
            <p class="muted" style="font-size:13px;line-height:1.7">
                No upcoming rides. Create a ride to start sharing your journey.
            </p>
        `;
        return;
    }

    const nextRide = upcoming[0];

    target.innerHTML = `
        <div class="pill">
            ${escapeHTML(nextRide.status)}
        </div>

        <h3 style="margin:14px 0 8px">
            ${escapeHTML(nextRide.pickupLocation)}
            → ${escapeHTML(nextRide.dropLocation)}
        </h3>

        <p class="muted" style="font-size:13px;line-height:1.7">
            ${escapeHTML(
                nextRide.departureTime
                    ? new Date(nextRide.departureTime).toLocaleString()
                    : "Departure time unavailable"
            )}
        </p>

        <p class="muted" style="font-size:13px">
            ${escapeHTML(nextRide.availableSeats ?? 0)} seats available
        </p>
    `;
}

async function loadMyRides() {

    const target = document.getElementById("myRideResults");

    if (!target) return;

    try {

        const rides = await api(API.MY_RIDES);

        const normalizedRides = Array.isArray(rides)
            ? rides
            : Array.isArray(rides?.value)
                ? rides.value
                : Array.isArray(rides?.content)
                    ? rides.content
                    : [];

        renderRiderEssentials(normalizedRides);


        if (!normalizedRides.length) {

            target.innerHTML = `

                <div class="panel empty-state">

                    <strong>No rides yet</strong>

                    Create your first ride to get started.

                </div>

            `;

            return;

        }


        target.innerHTML = normalizedRides.map(ride => `

            <article class="ride-card">

                <div>

                    <div class="ride-route">

                        ${escapeHTML(ride.pickupLocation)}

                        <span class="route-line"></span>

                        ${escapeHTML(ride.dropLocation)}

                    </div>

                    <div class="ride-meta">

                        <span>${escapeHTML(ride.departureTime)}</span>

                        <span>${escapeHTML(ride.status)}</span>

                        <span>${escapeHTML(ride.availableSeats)} seats available</span>

                    </div>

                </div>


                <div style="display:flex;gap:8px;flex-wrap:wrap">

                    ${ride.status === "DRAFT" ? `

    <button class="btn btn-outline"
            data-action="editRide"
            data-id="${escapeHTML(ride.id || ride.rideId)}">
        Edit draft
    </button>

    <button class="btn btn-primary"
            data-action="publishRide"
            data-id="${escapeHTML(ride.id || ride.rideId)}">
        Publish
    </button>

` : ""}

                    ${ride.status === "PUBLISHED" ? `
    <button class="btn btn-primary"
            data-action="startRide"
            data-id="${escapeHTML(ride.id || ride.rideId)}">
        Start ride
    </button>
` : ""}

${ride.status === "ACTIVE" ? `
    <button class="btn btn-primary"
            data-action="completeRide"
            data-id="${escapeHTML(ride.id || ride.rideId)}">
        Complete ride
    </button>
` : ""}

                    <button class="btn btn-outline"
                            data-action="cancelRide"
                            data-id="${escapeHTML(ride.id || ride.rideId)}"
                            ${ride.status === "CANCELLED" ||
                              ride.status === "COMPLETED" ||
                              ride.status === "ACTIVE"
                                ? "disabled"
                                : ""}>

                        Cancel

                    </button>

                </div>

            </article>

        `).join("");


    } catch (error) {

        target.innerHTML = `

            <div class="panel empty-state">

                <strong>Unable to load rides</strong>

                ${escapeHTML(error.message)}

            </div>

        `;

    }

}


async function accountProfilePage() {
    setNavigation();

    let user;

    try {
        user = await session.refreshUser();
    } catch (error) {
        showToast("Unable to load your account details.");
        return dashboardPage();
    }

    view.innerHTML = `
        <section class="app-shell profile-page">

            <div class="app-head">
                <div>
                    <div class="eyebrow">YOUR RIDERZ ACCOUNT</div>
                    <h1>Account Profile</h1>
                    <p>Your personal information and account details.</p>
                </div>
            </div>

            <section class="panel account-profile-panel">

                <div class="profile-section-heading">
                    <div>
                        <div class="eyebrow">PERSONAL INFORMATION</div>
                        <h2>Account details</h2>
                        <p class="muted">
                            These details belong to your Riderz account.
                        </p>
                    </div>
                    <span class="profile-status">Traveler account</span>
                </div>

                <div class="account-details-grid">

                    <div class="field">
                        <label>Full name</label>
                        <input value="${escapeHTML(user?.username || "")}" readonly>
                    </div>

                    <div class="field">
                        <label>Email address</label>
                        <input value="${escapeHTML(user?.email || "")}" readonly>
                    </div>

                    <div class="field">
                        <label>Mobile number</label>
                        <input value="${escapeHTML(user?.phone || "")}" readonly>
                    </div>

                    <div class="field">
                        <label>Gender</label>
                        <input value="${escapeHTML(user?.gender || "Not provided")}" readonly>
                    </div>

                </div>

            </section>

            <section class="panel">
                <div class="eyebrow">RIDER WORKSPACE</div>
                <h2 style="margin-top:10px">Vehicle Profile</h2>
                <p class="muted">
                    Manage your vehicle information separately.
                    Completing this profile is optional for Traveler access.
                </p>

                <button class="btn btn-primary"
                        data-nav="vehicleProfile">
                    Manage Vehicle Profile
                </button>
            </section>

            <button class="btn btn-outline"
                    data-nav="dashboard">
                Back to dashboard
            </button>

        </section>
    `;
}


async function riderProfilePage(existing = null) {

    setNavigation();

    const user = await session.refreshUser();
    let amenities = [];
    try {
        amenities = await api(API.AMENITIES, { auth: true });
    } catch (error) {
        showToast("Amenities could not be loaded. You can still edit vehicle details.");
    }

    const capacity = Number(existing?.seatingCapacity || 5);
    const images = capacity === 7
        ? [
            ["vehicle-7-seat-interior.webp", "7-seat interior"],
            //["vehicle-7-seat-interior-black.webp", "7-seat dark interior"],
            ["vehicle-front-three-quarter.webp", "Front three-quarter view"],
            ["vehicle-front.webp", "Front view"],
            ["vehicle-side.webp", "Side view"],
        ]
        : [
            ["vehicle-5-seat-interior.webp", "5-seat interior"],
            //["vehicle-5-seat-interior-black.webp", "5-seat dark interior"],
            ["vehicle-front-detail.webp", "Front detail"],
            ["vehicle-side-profile.webp", "Side profile"],
            ["vehicle-rear-three-quarter.webp", "Rear three-quarter view"]
        ];

    const selectedAmenities = new Set(existing?.amenities || []);
    const isEnabled = Boolean(existing?.profileCompleted);
    const riderAlreadyEnabled = isEnabled;
    const amenityMarkup = amenities.map(item => `
        <label class="amenity-option">
            <input type="checkbox" name="amenities" value="${escapeHTML(item.name)}"
                ${selectedAmenities.has(item.name) ? "checked" : ""}>
            <span>${escapeHTML(item.name)}</span>
        </label>
    `).join("");

    view.innerHTML = `
        <section class="app-shell profile-page">
            <div class="app-head">
                <div>
                    <div class="eyebrow">YOUR RIDERZ PROFILE</div>
                    <h1>One profile. Two ways to travel.</h1>
                    <p>Manage your account and choose whether you'd also like to share rides.</p>
                </div>
            </div>

            <section class="panel rider-toggle-panel">
                <div class="rider-toggle-copy">
                    <span class="eyebrow">RIDER MODE</span>
                    <h2>${riderAlreadyEnabled ? "You're already a Rider" : "Become a Rider"}</h2>
                    <p class="muted">
                        ${riderAlreadyEnabled
                            ? "Your Rider profile is active. You can continue editing your vehicle details below."
                            : "Offer seats on journeys you're already taking. Your Traveler account and bookings remain unchanged."}
                    </p>
                </div>

                <label class="switch-control"
                        aria-label="Rider profile status">
                    <input id="riderEnabled"
                            type="checkbox"
                            ${isEnabled ? "checked disabled" : ""}>
                    <span class="switch-track"></span>
                </label>
            </section>

            <section id="vehicleProfileSection" class="panel vehicle-profile-panel">
                <div class="profile-section-heading">
                    <div>
                        <div class="eyebrow">YOUR RIDER VEHICLE PROFILE</div>
                        <h1>Your vehicle details</h1>
                        <p>Manage your vehicle and the information passengers see.</p>
                    </div>
                    <span class="profile-status" id="vehicleStatus">${isEnabled ? "Rider profile enabled" : "Optional"}</span>
                </div>

                <form id="riderProfileForm">
                    <div class="vehicle-editor-grid">
                        <div class="vehicle-gallery" id="vehicleGallery">
                            <div class="vehicle-main-image">
                                <img id="vehiclePreview" src="./assets/vehicles/${images[0][0]}" alt="${images[0][1]}">
                                <span class="vehicle-image-label" id="vehicleImageLabel">${images[0][1]}</span>
                            </div>
                            <div class="vehicle-thumbnails" id="vehicleThumbnails">
                                ${images.map((image, index) => `
                                    <button type="button" class="vehicle-thumb ${index === 0 ? "active" : ""}"
                                        data-vehicle-image="${image[0]}" data-image-label="${image[1]}"
                                        aria-label="Show ${image[1]}">
                                        <img src="./assets/vehicles/${image[0]}" alt="">
                                    </button>
                                `).join("")}
                            </div>
                            <p class="muted gallery-caption">Vehicle imagery is illustrative. Select a view to preview the cabin and exterior.</p>
                        </div>

                        <div class="vehicle-fields">
                            <div class="field">
                                <label for="seatingCapacity">Seating capacity</label>
                                <div class="capacity-picker">
                                    <label class="capacity-option">
                                        <input type="radio" name="seatingCapacity" value="5" ${capacity === 5 ? "checked" : ""}>
                                        <span><strong>5 seater</strong><small>Driver + 4 passengers</small></span>
                                    </label>
                                    <label class="capacity-option">
                                        <input type="radio" name="seatingCapacity" value="7" ${capacity === 7 ? "checked" : ""}>
                                        <span><strong>7 seater</strong><small>Driver + 6 passengers</small></span>
                                    </label>
                                </div>
                            </div>

                            <div class="field">
                                <label for="vehicleName">Vehicle name / model</label>
                                <input id="vehicleName" name="vehicleName" required maxlength="100"
                                    value="${escapeHTML(existing?.vehicleName || "")}" placeholder="e.g. Maruti Swift">
                            </div>

                            <div class="field">
                                <label for="fixedPickupLocation">Usual pickup location</label>
                                <input id="fixedPickupLocation" name="fixedPickupLocation"
                                    value="${escapeHTML(existing?.fixedPickupLocation || "")}"
                                    placeholder="e.g. Nellore Railway Station">
                            </div>

                            <div class="field">
                                <label for="demoIdentityNumber">Demo identity number <span class="muted">(optional)</span></label>
                                <input id="demoIdentityNumber" name="demoIdentityNumber" inputmode="numeric"
                                    maxlength="12" pattern="[0-9]{12}" placeholder="12 digits (optional)">
                            </div>
                        </div>
                    </div>

                    <div class="amenities-section">
                        <div class="profile-section-heading">
                            <div>
                                <h3>Vehicle amenities</h3>
                                <p class="muted">Select the features available to your passengers.</p>
                            </div>
                        </div>
                        <div class="amenity-options" id="amenityOptions">
                            ${amenityMarkup || `<p class="muted">No amenities are currently available.</p>`}
                        </div>
                        <div class="add-amenity-row">
                            <div class="field">
                                <label for="customAmenity">Add a custom amenity</label>
                                <input id="customAmenity" maxlength="50" placeholder="e.g. Child seat">
                            </div>
                            <button type="button" class="btn btn-outline" id="addAmenityButton">Add amenity</button>
                        </div>
                        <p class="muted" id="amenityMessage" role="status"></p>
                    </div>

                    <div class="form-error" id="profileError"></div>
                    <div class="profile-form-actions">
                        <button class="btn btn-primary" type="submit" id="saveProfileButton">Save vehicle profile</button>
                        <button class="btn btn-quiet" type="button" data-action="dashboard">Back to dashboard</button>
                    </div>
                </form>
            </section>
        </section>
    `;

    const toggle = document.getElementById("riderEnabled");
    const vehicleSection = document.getElementById("vehicleProfileSection");
    toggle.addEventListener("change", () => {
        document.getElementById("vehicleStatus").textContent = toggle.checked ? "Rider profile enabled" : "Optional";
        if (toggle.checked) {
            vehicleSection.scrollIntoView({ behavior: "smooth", block: "start" });
        } else if (!existing?.profileCompleted) {
            showToast("Rider mode is optional. Your Traveler account remains active.");
        }
    });

    document.querySelectorAll('input[name="seatingCapacity"]').forEach(radio => {
        radio.addEventListener("change", () => renderVehicleGallery(Number(radio.value)));
    });

    document.getElementById("addAmenityButton").addEventListener("click", async () => {
        const input = document.getElementById("customAmenity");
        const name = input.value.trim();
        const message = document.getElementById("amenityMessage");
        if (!name) {
            message.textContent = "Enter an amenity name first.";
            return;
        }
        try {
            const added = await api(API.AMENITIES, { method: "POST", body: { name } });
            appendAmenityOption(added.name, true);
            input.value = "";
            message.textContent = `"${added.name}" added to the amenity list.`;
        } catch (error) {
            message.textContent = error.status === 409
                ? "That amenity already exists. Select it from the list."
                : error.message;
        }
    });

    document.querySelectorAll("[data-vehicle-image]").forEach(button => {
        button.addEventListener("click", () => {
            document.getElementById("vehiclePreview").src = `./assets/vehicles/${button.dataset.vehicleImage}`;
            document.getElementById("vehicleImageLabel").textContent = button.dataset.imageLabel;
            document.querySelectorAll(".vehicle-thumb").forEach(item => item.classList.toggle("active", item === button));
        });
    });
}

function renderVehicleGallery(capacity) {
    const images = capacity === 7
        ? [
            ["vehicle-7-seat-interior.webp", "7-seat interior"],
            //["vehicle-7-seat-interior-black.webp", "7-seat dark interior"],
            ["vehicle-front-three-quarter.webp", "Front three-quarter view"],
            ["vehicle-front.webp", "Front view"],
            ["vehicle-side.webp", "Side view"],
        ]
        : [
            ["vehicle-5-seat-interior.webp", "5-seat interior"],
            //["vehicle-5-seat-interior-black.webp", "5-seat dark interior"],
            ["vehicle-front-detail.webp", "Front detail"],
            ["vehicle-side-profile.webp", "Side profile"],
            ["vehicle-rear-three-quarter.webp", "Rear three-quarter view"]
        ];

    document.getElementById("vehiclePreview").src = `./assets/vehicles/${images[0][0]}`;
    document.getElementById("vehiclePreview").alt = images[0][1];
    document.getElementById("vehicleImageLabel").textContent = images[0][1];
    document.getElementById("vehicleThumbnails").innerHTML = images.map((image, index) => `
        <button type="button" class="vehicle-thumb ${index === 0 ? "active" : ""}"
            data-vehicle-image="${image[0]}" data-image-label="${image[1]}" aria-label="Show ${image[1]}">
            <img src="./assets/vehicles/${image[0]}" alt="">
        </button>
    `).join("");
    document.querySelectorAll("[data-vehicle-image]").forEach(button => {
        button.addEventListener("click", () => {
            document.getElementById("vehiclePreview").src = `./assets/vehicles/${button.dataset.vehicleImage}`;
            document.getElementById("vehicleImageLabel").textContent = button.dataset.imageLabel;
            document.querySelectorAll(".vehicle-thumb").forEach(item => item.classList.toggle("active", item === button));
        });
    });
}

function appendAmenityOption(name, selected = false) {
    const container = document.getElementById("amenityOptions");
    const existing = Array.from(container.querySelectorAll('input[name="amenities"]'))
        .find(input => input.value.toLowerCase() === name.toLowerCase());
    if (existing) {
        existing.checked = selected || existing.checked;
        return;
    }
    const label = document.createElement("label");
    label.className = "amenity-option";
    const checkbox = document.createElement("input");
    checkbox.type = "checkbox";
    checkbox.name = "amenities";
    checkbox.value = name;
    checkbox.checked = selected;
    const span = document.createElement("span");
    span.textContent = name;
    label.append(checkbox, span);
    container.append(label);
}

async function saveRiderProfile(event) {
    event.preventDefault();
    const form = event.target;
    const errorNode = document.getElementById("profileError");
    const submitButton = document.getElementById("saveProfileButton");
    const data = new FormData(form);
    const identity = String(data.get("demoIdentityNumber") || "").trim();
    if (identity && !/^[0-9]{12}$/.test(identity)) {
        errorNode.textContent = "Enter exactly 12 digits for the demo identity number.";
        return;
    }
    const capacity = Number(data.get("seatingCapacity"));
    if (![5, 7].includes(capacity)) {
        errorNode.textContent = "Choose a 5-seat or 7-seat vehicle.";
        return;
    }
    const amenities = Array.from(form.querySelectorAll('input[name="amenities"]:checked'))
        .map(input => input.value);
    const profileData = {
        vehicleName: String(data.get("vehicleName") || "").trim(),
        seatingCapacity: capacity,
        amenities,
        fixedPickupLocation: String(data.get("fixedPickupLocation") || "").trim(),
        demoIdentityNumber: identity
    };
    if (!profileData.vehicleName) {
        errorNode.textContent = "Enter your vehicle name or model.";
        return;
    }
    submitButton.disabled = true;
    submitButton.textContent = "Saving profile...";
    try {
        await session.updateRiderProfile(profileData);
        const riderToggle = document.getElementById("riderEnabled");
        if (riderToggle) riderToggle.checked = true;
        currentMode = "rider";
        localStorage.setItem("riderz.mode", currentMode);
        showToast("Rider profile saved successfully.");
        await dashboardPage();
    } catch (error) {
        errorNode.textContent = error.message;
        submitButton.disabled = false;
        submitButton.textContent = "Save vehicle profile";
    }
}

async function createRidePage(editRideId = null) {

    let existingRide = null;

    if (editRideId) {
        try {
            existingRide = await api(API.RIDE_BY_ID(editRideId));

            if (existingRide.status !== "DRAFT") {
                showToast("Only draft rides can be edited here.");
                return dashboardPage();
            }

        } catch (error) {
            showToast(error.message);
            return dashboardPage();
        }
    }

    view.innerHTML = `

        <section class="app-shell">

            <div class="profile-card">

                <div class="panel">

                    <div class="eyebrow">
                        RIDER WORKSPACE
                    </div>

                    <h1 style="font:800 30px Manrope">
                        ${existingRide ? "Edit ride draft" : "Create a ride"}
                    </h1>

                    <p class="muted">
                        ${existingRide
                            ? "Update your journey details before publishing."
                            : "Enter your journey details and passenger seat pricing."}
                    </p>


                    <form id="createRideForm">

                        <div class="field">

                            <label for="pickupLocation">
                                Pickup location
                            </label>

                            <input
                                id="pickupLocation"
                                name="pickupLocation"
                                required
                                placeholder="Starting point"
                            >

                        </div>


                        <div class="field">

                            <label for="dropLocation">
                                Destination
                            </label>

                            <input
                                id="dropLocation"
                                name="dropLocation"
                                required
                                placeholder="Destination"
                            >

                        </div>


                        <div class="field">

                            <label for="departureTime">
                                Departure date and time
                            </label>

                            <input
                                id="departureTime"
                                name="departureTime"
                                type="datetime-local"
                                required
                            >

                        </div>


                        <div class="field">

                            <label for="pricingMode">
                                Pricing mode
                            </label>

                            <select id="pricingMode" name="pricingMode">

                                <option value="COMMON">
                                    Common pricing
                                </option>

                                <option value="INDIVIDUAL">
                                    Individual seat pricing
                                </option>

                            </select>

                        </div>


                        <div id="commonPricing">

                            <div class="field">

                                <label for="pricePerSeat">
                                    Fare per passenger seat (₹)
                                </label>

                                <input
                                    id="pricePerSeat"
                                    name="pricePerSeat"
                                    type="number"
                                    min="0.01"
                                    step="0.01"
                                    value="300"
                                >

                            </div>

                        </div>


                        <div id="individualPricing" class="hide">

                            <p class="muted">
                                Select the passenger seats you want to offer
                                and assign each a fare.
                            </p>

                            <div id="individualSeatPrices"></div>

                        </div>


                        <div class="form-error"
                             id="rideError"></div>


                        <button class="btn btn-primary btn-block"
                                type="submit">

                            ${existingRide ? "Update draft" : "Save ride as draft"}

                        </button>


                        <button class="btn btn-quiet"
                                type="button"
                                data-action="dashboard">
                            Back to Rider dashboard
                        </button>

                    </form>

                </div>

            </div>

        </section>

    `;


    const form = document.getElementById("createRideForm");

    // Attach the existing submit handler.
    form.addEventListener("submit", saveRide);

    // Attach the pricing-mode handler.
    document.getElementById("pricingMode").addEventListener(
        "change",
        updatePricingFields
    );

    if (existingRide) {

        // Preserve the ID so saveRide() knows this is an update.
        form.dataset.editRideId = existingRide.id;

        // Restore basic ride details.
        document.getElementById("pickupLocation").value =
            existingRide.pickupLocation || "";

        document.getElementById("dropLocation").value =
            existingRide.dropLocation || "";

        document.getElementById("departureTime").value =
            existingRide.departureTime
                ? existingRide.departureTime.slice(0, 16)
                : "";

        // Restore pricing mode and render its corresponding fields.
        document.getElementById("pricingMode").value =
            existingRide.pricingMode || "COMMON";

        await updatePricingFields();

        if (existingRide.pricingMode === "COMMON") {

            document.getElementById("pricePerSeat").value =
                existingRide.pricePerSeat ?? "";

        } else {

            const seatPrices = existingRide.seatPrices || {};
            const seats = existingRide.seats || {};

            Object.entries(seats).forEach(([seatId, seat]) => {

                // Only restore seats that were originally offered.
                if (seat.status !== "AVAILABLE") {
                    return;
                }

                const input = document.querySelector(
                    `.individual-seat-price[data-seat="${seatId}"]`
                );

                if (input) {
                    input.value =
                        seatPrices[seatId] ?? seat.price ?? "";
                }

            });

        }

    } else {

        await updatePricingFields();

    }

}


async function updatePricingFields() {

    const mode = document.getElementById("pricingMode").value;

    const common = document.getElementById("commonPricing");
    const individual = document.getElementById("individualPricing");

    const isIndividual = mode === "INDIVIDUAL";

    common.classList.toggle("hide", isIndividual);
    individual.classList.toggle("hide", !isIndividual);

    if (isIndividual) {
        await renderIndividualSeatPrices();
    }

}


async function renderIndividualSeatPrices() {

    const profile = await session.getRiderProfile();

    const count = Number(profile.seatingCapacity) === 7 ? 6 : 4;

    const target = document.getElementById("individualSeatPrices");

    if (!target) return;

    target.innerHTML = Array.from({ length: count }, (_, index) => {

        const seatId = `P${index + 1}`;

        return `

            <div class="field">

                <label for="price-${seatId}">
                    ${seatId} fare (₹)
                </label>

                <input
                    id="price-${seatId}"
                    class="individual-seat-price"
                    data-seat="${seatId}"
                    type="number"
                    min="0.01"
                    step="0.01"
                    placeholder="Enter fare"
                >

            </div>

        `;

    }).join("");

}


async function saveRide(event) {

    event.preventDefault();

    const form = event.currentTarget;

    const editRideId = form.dataset.editRideId || null;

    const data = new FormData(form);

    const profile = await session.getRiderProfile();

    const count = Number(profile.seatingCapacity) === 7 ? 6 : 4;

    const offeredSeatIds = [];

    const pricingMode = String(data.get("pricingMode"));

    let seatPrices = {};

    let pricePerSeat = null;


    if (pricingMode === "COMMON") {

        pricePerSeat = Number(data.get("pricePerSeat"));

        if (!Number.isFinite(pricePerSeat) || pricePerSeat <= 0) {

            document.getElementById("rideError").textContent =
                "Enter a valid fare per seat.";

            return;

        }

        for (let i = 1; i <= count; i++) {

            offeredSeatIds.push(`P${i}`);

        }

    } else {

        const priceInputs = document.querySelectorAll(
            ".individual-seat-price"
        );

        priceInputs.forEach(input => {

            const value = Number(input.value);

            if (input.value && Number.isFinite(value) && value > 0) {

                offeredSeatIds.push(input.dataset.seat);

                seatPrices[input.dataset.seat] = value;

            }

        });


        if (!offeredSeatIds.length) {

            document.getElementById("rideError").textContent =
                "Offer at least one passenger seat with a valid fare.";

            return;

        }

    }


    const departureValue = data.get("departureTime");

    const departureTime = departureValue
        ? departureValue.replace("T", "T") + ":00" 
        : "";


    const request = {

        pickupLocation: String(data.get("pickupLocation")).trim(),

        dropLocation: String(data.get("dropLocation")).trim(),

        departureTime,

        offeredSeatIds,

        pricingMode,

        pricePerSeat,

        seatPrices

    };


    try {

        await api(
            editRideId
                ? API.UPDATE_RIDE(editRideId)
                : API.RIDES,
            {
                method: editRideId ? "PUT" : "POST",
                body: request
            }
        );

        showToast(
            editRideId
                ? "Ride draft updated successfully."
                : "Ride saved as draft."
        );

        await dashboardPage();

    } catch (error) {

        document.getElementById("rideError").textContent =
            error.message;

    }

}


async function showCheckout(bookingId) {
    if (checkoutTimer) clearInterval(checkoutTimer);
    setNavigation();

    view.innerHTML = `
        <section class="app-shell">
            <div class="app-head">
                <div><div class="eyebrow">TRAVELER CHECKOUT</div><h1>Complete your booking</h1>
                <p>Review your seats and choose how you will pay the Rider.</p></div>
                <button class="btn btn-outline" data-action="bookings">Back to my bookings</button>
            </div>
            <div id="checkoutContent" class="panel empty-state">Loading booking details...</div>
        </section>`;

    try {
        const booking = await api(API.BOOKING_BY_ID(bookingId));
        const target = document.getElementById("checkoutContent");
        if (!target) return;

        const expiry = booking.holdExpiresAt ? new Date(booking.holdExpiresAt) : null;
        const remaining = expiry ? expiry.getTime() - Date.now() : 0;
        const active = booking.status === "HELD" && remaining > 0;

        target.className = "checkout-panel";
        target.innerHTML = `
            <div class="checkout-grid">
                <section>
                    <div class="pill ${active ? "pill-warning" : ""}">${active ? "Seat hold active" : escapeHTML(booking.status || "Booking status")}</div>
                    <h2>${escapeHTML(booking.passengerName || session.user()?.username || "Traveler")}, your seats are waiting.</h2>
                    <p class="muted">Booking reference: <strong>${escapeHTML(booking.id || bookingId)}</strong></p>
                    <div class="checkout-detail">
                        <div><small>Selected seats</small><strong>${escapeHTML(booking.seatIds?.join(", ") || "—")}</strong></div>
                        <div><small>Pickup location</small><strong>${escapeHTML(booking.pickupLocation || "—")}</strong></div>
                        <div><small>Total fare</small><strong>₹${escapeHTML(booking.totalFare)} ${escapeHTML(booking.currency || "INR")}</strong></div>
                    </div>
                    ${active ? `<p class="hold-countdown">Complete checkout within <strong id="holdCountdown">02:00</strong></p>` :
                        `<p class="checkout-expired">${booking.status === "CONFIRMED" ? "This booking is already confirmed." : "This seat hold is no longer active. Please search again to select available seats."}</p>`}
                </section>
                <section class="payment-choice">
                    <h3>Payment preference</h3>
                    <button class="payment-option" type="button" data-payment-choice="rider" ${active ? "" : "disabled"}>
                        <span><strong>Pay directly to Rider</strong><small>Arrange payment directly with the Rider</small></span>
                        <span class="payment-option-check">✓</span>
                    </button>
                    <button class="payment-option payment-option-disabled" type="button" disabled>
                        <span><strong>UPI / Online payment</strong><small>Online payment integration is coming soon</small></span>
                        <span class="coming-soon">Coming soon</span>
                    </button>
                    <button class="btn btn-primary btn-block" data-action="confirmPayToRider"
                            data-id="${escapeHTML(bookingId)}" ${active ? "" : "disabled"}>
                        Confirm booking · Pay to Rider
                    </button>
                    <p class="booking-note">No money is collected online. The booking is confirmed now; payment remains pending until the trip is completed and the Rider acknowledges receiving it.</p>
                </section>
            </div>`;

        if (active) {
            const countdown = document.getElementById("holdCountdown");
            const updateCountdown = () => {
                const ms = Math.max(0, expiry.getTime() - Date.now());
                if (!countdown) return;
                const minutes = Math.floor(ms / 60000);
                const seconds = Math.floor((ms % 60000) / 1000);
                countdown.textContent = `${String(minutes).padStart(2, "0")}:${String(seconds).padStart(2, "0")}`;
                if (ms <= 0) {
                    clearInterval(checkoutTimer);
                    showToast("Your seat hold has expired.");
                    showCheckout(bookingId);
                }
            };
            updateCountdown();
            checkoutTimer = setInterval(updateCountdown, 1000);
        }
    } catch (error) {
        const target = document.getElementById("checkoutContent");
        if (target) target.innerHTML = `<strong>Unable to load checkout</strong><p>${escapeHTML(error.message)}</p>`;
    }
}

async function confirmPayToRider(bookingId, button) {
    if (button) {
        button.disabled = true;
        button.textContent = "Confirming booking...";
    }
    try {
        await api(API.PAYMENTS, {
            method: "POST",
            body: {
                bookingId,
                paymentMethod: "PAY_TO_RIDER",
                idempotencyKey: `riderz-pay-to-rider-${bookingId}`
            }
        });
        if (checkoutTimer) clearInterval(checkoutTimer);
        showToast("Pay to Rider selected. Your booking confirmation is processing.");
        await showMyBookings();
    } catch (error) {
        showToast(error.message);
        if (button) {
            button.disabled = false;
            button.textContent = "Try again · Pay to Rider";
        }
    }
}

async function loadPendingCheckoutSummary() {
    const target = document.getElementById("pendingCheckoutSummary");
    if (!target) return;
    try {
        const response = await api(API.MY_BOOKINGS);
        const bookings = Array.isArray(response) ? response
            : Array.isArray(response?.value) ? response.value : [];
        const pending = bookings
            .filter(booking => booking.status === "HELD" &&
                booking.holdExpiresAt && new Date(booking.holdExpiresAt).getTime() > Date.now())
            .sort((a, b) => new Date(a.holdExpiresAt) - new Date(b.holdExpiresAt))[0];

        target.innerHTML = pending ? `
            <div class="pending-checkout-card">
                <div><span class="pill pill-warning">Checkout pending</span>
                <strong>${escapeHTML(pending.seatIds?.join(", ") || "Selected seats")} · ₹${escapeHTML(pending.totalFare)}</strong>
                <small>Complete checkout before your seat hold expires.</small></div>
                <button class="btn btn-primary btn-block" data-action="continueCheckout" data-id="${escapeHTML(pending.id)}">Continue checkout</button>
            </div>` : "";
    } catch {
        target.innerHTML = "";
    }
}


async function loadUpcomingConfirmedBookings() {
    const target = document.getElementById("upcomingBookingsSummary");
    if (!target) return;

    try {
        const response = await api(API.MY_BOOKINGS);

        const bookings = Array.isArray(response)
            ? response
            : Array.isArray(response?.value)
                ? response.value
                : Array.isArray(response?.content)
                    ? response.content
                    : [];

        const confirmed = bookings.filter(
            booking => booking.status === "CONFIRMED"
        );

        if (!confirmed.length) {
            target.innerHTML = `
                <div class="upcoming-empty">
                    <span class="upcoming-empty-icon">✦</span>
                    <strong>No upcoming confirmed journeys</strong>
                    <small>Your confirmed trips will appear here.</small>
                </div>
            `;
            return;
        }

        // Reuse ride details for bookings belonging to the same ride.
        const rideCache = new Map();

        const journeys = await Promise.all(
            confirmed.map(async booking => {
                try {
                    let ridePromise = rideCache.get(booking.rideId);

                    if (!ridePromise) {
                        ridePromise = api(API.RIDE_BY_ID(booking.rideId));
                        rideCache.set(booking.rideId, ridePromise);
                    }

                    const ride = await ridePromise;
                    const departure = new Date(ride.departureTime);

                    if (
                        !ride.departureTime ||
                        Number.isNaN(departure.getTime()) ||
                        departure.getTime() <= Date.now()
                    ) {
                        return null;
                    }

                    return { booking, ride, departure };

                } catch (error) {
                    console.warn(
                        "Unable to load ride details for booking:",
                        booking.id,
                        error
                    );
                    return null;
                }
            })
        );

        const upcoming = journeys
            .filter(Boolean)
            .sort((a, b) => a.departure - b.departure);

        if (!target.isConnected) return;

        target.innerHTML = `
            <div class="upcoming-section">

                <div class="upcoming-heading">
                    <strong>Upcoming confirmed journeys</strong>
                    <span>${upcoming.length}</span>
                </div>

                ${upcoming.length
                    ? upcoming.map(({ booking, ride, departure }) => `
                        <article class="upcoming-journey-card">

                            <div class="upcoming-route">
                                <div>
                                    <strong>
                                        ${escapeHTML(ride.pickupLocation || booking.pickupLocation || "Pickup")}
                                    </strong>
                                    <span>→</span>
                                    <strong>
                                        ${escapeHTML(ride.dropLocation || "Destination")}
                                    </strong>
                                </div>

                                <span class="pill pill-success">
                                    Confirmed
                                </span>
                            </div>

                            <div class="upcoming-details">
                                <span>
                                    <strong>Departure</strong>
                                    ${escapeHTML(departure.toLocaleString(
                                        "en-IN",
                                        {
                                            day: "2-digit",
                                            month: "short",
                                            year: "numeric",
                                            hour: "2-digit",
                                            minute: "2-digit"
                                        }
                                    ))}
                                </span>

                                <span>
                                    <strong>Seats</strong>
                                    ${escapeHTML((booking.seatIds || []).join(", "))}
                                </span>
                            </div>

                            <div class="upcoming-footer">
                                <span>
                                    Booking confirmed · ${escapeHTML(booking.paymentStatus || "Payment pending")}
                                </span>
                                <strong>
                                    ₹${escapeHTML(booking.totalFare)}
                                </strong>
                            </div>

                        </article>
                    `).join("")
                    : `
                        <div class="upcoming-empty">
                            <strong>No future departures yet</strong>
                            <small>Your confirmed upcoming trips will appear here.</small>
                        </div>
                    `
                }

            </div>
        `;

    } catch (error) {
        console.error("Unable to load upcoming bookings:", error);

        if (target.isConnected) {
            target.innerHTML = `
                <div class="upcoming-empty">
                    <small>Upcoming journeys could not be loaded. Your bookings are still available under My Bookings.</small>
                </div>
            `;
        }
    }
}


async function showMyBookings() {
    if (checkoutTimer) clearInterval(checkoutTimer);
    setNavigation();
    view.innerHTML = `
        <section class="app-shell">
            <div class="app-head">
                <div><div class="eyebrow">TRAVELER WORKSPACE</div><h1>My bookings</h1>
                <p>Your booking and payment history.</p></div>
                <button class="btn btn-outline" data-nav="dashboard">Back to dashboard</button>
            </div>
            <div id="bookingResults" class="ride-list"><div class="panel empty-state">Loading bookings...</div></div>
        </section>`;

    try {
        const response = await api(API.MY_BOOKINGS);
        const bookings = Array.isArray(response) ? response
            : Array.isArray(response?.value) ? response.value
            : Array.isArray(response?.content) ? response.content : [];
        const target = document.getElementById("bookingResults");
        if (!target) return;

        target.innerHTML = bookings.length ? bookings
            .sort((a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0))
            .map(booking => {
                const expiry = booking.holdExpiresAt ? new Date(booking.holdExpiresAt).getTime() : 0;
                const canContinue = booking.status === "HELD" && expiry > Date.now();
                const canCancel = ["HELD", "CONFIRMING", "CONFIRMED"].includes(
                    String(booking.status || "").toUpperCase()
                );
                return `
                    <article class="ride-card booking-card">
                        <div>
                            <strong>Booking ${escapeHTML(booking.id)}</strong>
                            <div class="ride-meta">
                                <span>Ride: ${escapeHTML(booking.rideId)}</span>
                                <span>Seats: ${escapeHTML((booking.seatIds || []).join(", "))}</span>
                                <span>${escapeHTML(booking.status)}</span>
                                <span>Payment: ${escapeHTML(booking.paymentStatus)}</span>
                            </div>
                            ${canContinue ? `<p class="booking-note">Your seat hold is still active. Continue checkout before it expires.</p>` : ""}
                            ${booking.status === "EXPIRED" ? `<p class="booking-note">The two-minute seat hold expired. Search again to book available seats.</p>` : ""}
                        </div>
                        <div class="booking-card-actions">
                            <div class="ride-price">₹${escapeHTML(booking.totalFare)}<small>${escapeHTML(booking.currency || "INR")}</small></div>
                            ${canContinue ? `<button class="btn btn-primary" data-action="continueCheckout" data-id="${escapeHTML(booking.id)}">Continue checkout</button>` : ""}
                            ${canCancel ? `<button class="btn btn-outline" data-action="cancelBooking" data-id="${escapeHTML(booking.id)}">Cancel booking</button>` : ""}
                        </div>
                    </article>`;
            }).join("")
            : `<div class="panel empty-state"><strong>No bookings found</strong>Your bookings will appear here.</div>`;
    } catch (error) {
        const target = document.getElementById("bookingResults");
        if (target) target.innerHTML = `<div class="panel empty-state">${escapeHTML(error.message)}</div>`;
    }
}


async function changeMode(mode) {
    if (!session.isAuthenticated()) {
        return authenticationPage("login");
    }

    if (mode === "traveler") {
        currentMode = "traveler";
        landingMode = "traveler";

        localStorage.setItem("riderz.mode", "traveler");

        setTheme("traveler");

        return dashboardPage();
    }

    currentMode = "rider";
    landingMode = "rider";

    localStorage.setItem("riderz.mode", "rider");

    setTheme("rider");

    try {
        const profile = await session.getRiderProfile();

        if (!profile.profileCompleted) {
            return riderProfilePage(profile);
        }

        return dashboardPage();

    } catch (error) {
        return riderProfilePage(null);
    }
}



document.addEventListener("click", async event => {

    // Riderz logo: return to the correct home page.
    const brandElement = event.target.closest("#brandLogo");

    if (brandElement) {
        event.preventDefault();

        if (session.isAuthenticated()) {
            // Preserve the currently selected Traveler/Rider workspace.
            return dashboardPage();
        }

        // Public visitors always return to the public landing page.
        currentMode = "traveler";
        landingMode = "traveler";
        setTheme("traveler");

        return landingPage();
    }

    const actionElement = event.target.closest("[data-action]");
    const navElement = event.target.closest("[data-nav]");
    const modeElement = event.target.closest("[data-mode]");
    const landingModeElement = event.target.closest("[data-landing-mode]");

    const action = actionElement?.dataset.action;
    const nav = navElement?.dataset.nav;
    const mode = modeElement?.dataset.mode;

    // Close the username menu when clicking outside it.
    if (!event.target.closest(".user-menu")) {
        const dropdown = document.getElementById("userDropdown");
        const trigger = document.querySelector(".user-menu-trigger");

        if (dropdown) dropdown.hidden = true;
        if (trigger) trigger.setAttribute("aria-expanded", "false");
    }

    // Toggle username dropdown.
    if (action === "toggleUserMenu") {
        const dropdown = document.getElementById("userDropdown");

        if (!dropdown) return;

        dropdown.hidden = !dropdown.hidden;

        actionElement.setAttribute(
            "aria-expanded",
            String(!dropdown.hidden)
        );

        return;
    }


    if (mode) {

        return changeMode(mode);

    }

    if (landingModeElement && action === "register") {
        landingMode = landingModeElement.dataset.landingMode;
        localStorage.setItem("riderz.mode", landingMode);
        return authenticationPage("register");
    }

    if (landingModeElement) {

        landingMode = landingModeElement.dataset.landingMode;

        setTheme(landingMode);

        document.querySelectorAll("[data-landing-mode]").forEach(button => {

            button.classList.toggle(
                "active",
                button.dataset.landingMode === landingMode
            );

        });

        return;
    }

    

    if (action === "togglePassword") {
        const password = document.getElementById("password");

        if (!password) return;

        const showing = password.type === "text";

        password.type = showing ? "password" : "text";

        actionElement.setAttribute(
            "aria-label",
            showing ? "Show password" : "Hide password"
        );

        actionElement.setAttribute(
            "aria-pressed",
            String(!showing)
        );

        actionElement.querySelector(".password-eye").textContent =
            showing ? "◉" : "◎";

        return;
    }


    if (action === "login" || action === "register") {

        localStorage.setItem("riderz.mode", landingMode);

        return authenticationPage(action);

    }


    if (action === "logout") {

        session.clear();
        landingMode = "traveler";
        setTheme(
            session.isAuthenticated() ? currentMode : "traveler"
        );

        currentMode = "traveler";

        landingPage();

        showToast("You have logged out.");

        return;

    }


    if (action === "dashboard") {
        return dashboardPage();
    }

    if (action === "createRide") {

        return createRidePage();

    }

    if (action === "editRide") {
        return createRidePage(actionElement.dataset.id);
    }


    if (action === "editProfile") {

        try {

            return riderProfilePage(await session.getRiderProfile());

        } catch {

            return riderProfilePage(null);

        }

    }


    if (action === "continueCheckout") {
        return showCheckout(actionElement.dataset.id);
    }

    if (action === "cancelBooking") {
        const bookingId = actionElement.dataset.id;
        if (!confirm("Cancel this booking? The associated seats will be released if cancellation is accepted.")) {
            return;
        }
        actionElement.disabled = true;
        actionElement.textContent = "Cancelling...";
        try {
            const result = await api(API.CANCEL_BOOKING(bookingId), {
                method: "POST"
            });
            showToast(result?.message || "Booking cancellation accepted.");
            await showMyBookings();
        } catch (error) {
            showToast(error.message);
            actionElement.disabled = false;
            actionElement.textContent = "Cancel booking";
        }
        return;
    }

    if (action === "confirmPayToRider") {
        return confirmPayToRider(actionElement.dataset.id, actionElement);
    }

    if (action === "bookings") {

        return showMyBookings();

    }


    if (action === "refreshRides") {

        return loadMyRides();

    }


    if (action === "publishRide") {

        const rideId = actionElement.dataset.id;

        if (!confirm("Publish this ride? It will become visible in Traveler search.")) {
            return;
        }

        try {

            await api(API.PUBLISH_RIDE(rideId), {
                method: "PUT"
            });

            showToast("Ride published successfully.");

            await loadMyRides();

        } catch (error) {

            showToast(error.message);

        }

        return;

    }

    if (action === "startRide" || action === "completeRide") {
        const rideId = actionElement.dataset.id;

        const isStarting = action === "startRide";

        const confirmed = confirm(
            isStarting
                ? "Start this ride now?"
                : "Mark this ride as completed?"
        );

        if (!confirmed) return;

        try {
            await api(
                isStarting
                    ? API.START_RIDE(rideId)
                    : API.COMPLETE_RIDE(rideId),
                { method: "PUT" }
            );

            showToast(
                isStarting
                    ? "Ride started successfully."
                    : "Ride completed successfully."
            );

            await loadMyRides();

        } catch (error) {
            showToast(error.message);
        }

        return;
    }

    if (action === "cancelRide") {

        const rideId = actionElement.dataset.id;

        if (!confirm("Are you sure you want to cancel this ride?")) {
            return;
        }

        try {

            await api(API.CANCEL_RIDE(rideId), {
                method: "PUT"
            });

            showToast("Ride cancelled.");

            await loadMyRides();

        } catch (error) {

            showToast(error.message);

        }

        return;

    }


    if (nav === "dashboard") {
        return dashboardPage();
    }

    if (nav === "rides") {
        return dashboardPage();
    }

    if (nav === "bookings") {
        return showMyBookings();
    }


    if (nav === "accountProfile") {
        return accountProfilePage();
    }

    if (nav === "vehicleProfile") {
        const profile = await session.getRiderProfile().catch(() => null);
        return riderProfilePage(profile);
    }

    if (nav === "home") {

        return landingPage();

    }

});


document.addEventListener("submit", async event => {

    if (event.target.id === "riderProfileForm") {

        return saveRiderProfile(event);

    }


    if (event.target.id !== "authForm") {

        return;

    }


    event.preventDefault();

    const form = event.target;

    const data = new FormData(form);

    const errorNode = document.getElementById("authError");

    const submitButton = form.querySelector(
        'button[type="submit"]'
    );

    submitButton.disabled = true;

    submitButton.textContent = "Please wait...";

    errorNode.textContent = "";


    try {

        if (form.dataset.authMode === "register") {

            await session.register({

                email: String(data.get("email")).trim(),

                phone: String(data.get("phone")).trim(),

                username: String(data.get("username")).trim(),

                gender: String(data.get("gender")),

                password: String(data.get("password"))

            });


            showToast("Account created. Please log in.");

            return authenticationPage("login");

        }


        await session.login(

            String(data.get("email")).trim(),

            String(data.get("password"))

        );


        showToast("Welcome to Riderz.");

        await enterApplication(
            localStorage.getItem("riderz.mode") || "traveler"
        );


    } catch (error) {

        errorNode.textContent = error.message;

        submitButton.disabled = false;

        submitButton.textContent =
            form.dataset.authMode === "register"
                ? "Create account ↗"
                : "Log in ↗";

    }

});


document.addEventListener("riderz:unauthorized", () => {

    session.clear();

    currentMode = "traveler";

    landingPage();

    showToast("Session expired. Please log in again.");

});


document.getElementById("loginButton")?.addEventListener(
    "click",
    () => authenticationPage("login")
);


document.getElementById("registerButton")?.addEventListener(
    "click",
    () => authenticationPage("register")
);


if (session.isAuthenticated()) {
    enterApplication(
        localStorage.getItem("riderz.mode") === "rider"
            ? "rider"
            : "traveler"
    );
} else {
    currentMode = "traveler";
    landingMode = "traveler";
    landingPage();
}
