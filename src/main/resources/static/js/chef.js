"use strict";

const $ = id => document.getElementById(id);

let orders = [];
let busy = false;
let online = false;
let pendingRefresh = null;
let toastTimer;


// 01. API CONNECTION

async function api(url, options = {}) {

    const method = (options.method || "GET").toUpperCase();

    const headers = new Headers(options.headers || {});

    if (!["GET", "HEAD", "OPTIONS"].includes(method)) {

        const csrfResponse = await fetch("/api/auth/csrf", {
            credentials: "same-origin",
            cache: "no-store"
        });

        if (!csrfResponse.ok) {
            throw new Error("Unable to obtain security token.");
        }

        const csrf = await csrfResponse.json();

        headers.set(csrf.headerName, csrf.token);
    }

    const response = await fetch(url, {
        ...options,
        headers: headers,
        credentials: "same-origin",
        cache: "no-store"
    });

    if (response.status === 401 ||
        (response.redirected &&
         new URL(response.url).pathname === "/login")) {

        window.location.replace("/login");

        throw new Error("Session expired.");
    }

    if (response.status === 403) {
        throw new Error("Access denied.");
    }

    const contentType =
        response.headers.get("content-type") || "";

    const data = contentType.includes("application/json")
        ? await response.json()
        : {};

    if (!response.ok) {
        throw new Error(
            data.error ||
            data.message ||
            "Request failed."
        );
    }

    return data;
}

function escapeHTML(value) {

    return String(value ?? "").replace(
        /[&<>"']/g,
        char => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#39;"
        })[char]
    );
}


// 02. KITCHEN CLOCK

function updateClock() {

    $("kitchenClock").textContent =
        new Date().toLocaleTimeString("en-IN", {
            hour: "2-digit",
            minute: "2-digit",
            second: "2-digit",
            hour12: true
        });
}

updateClock();

setInterval(updateClock, 1000);


// 03. ORDER CARDS

function orderCard(order) {

    const stage = {
        PLACED: "waiting",
        COOKING: "cooking",
        READY_FOR_PICKUP: "ready"
    }[order.status];

    let action = "";

    if (order.status === "COOKING") {

        action = `
            <button type="button"
                    class="ready-button"
                    data-ready-id="${Number(order.orderId)}"
                    ${busy || !online ? "disabled" : ""}>

                Mark as ready

            </button>
        `;
    }

    if (order.status === "READY_FOR_PICKUP") {

        action = `
            <div class="ready-message">
                Ready for collection
            </div>
        `;
    }

    return `

        <article class="kitchen-order ${stage}">

            <div class="kitchen-order-header">

                <span class="kitchen-order-id">
                    ORDER #${Number(order.orderId)}
                </span>

            </div>

            <h3>${escapeHTML(order.itemName)}</h3>

            <div class="kitchen-quantity">
                Quantity: ${Number(order.quantity)}
            </div>

            ${order.spiceLevel
                ? `<p>Spice: ${escapeHTML(order.spiceLevel)}</p>`
                : ""}

            <p>
                ${stage === "waiting"
                    ? "Waiting in queue"
                    : stage === "cooking"
                        ? "Preparation in progress"
                        : "Preparation completed"}
            </p>

            ${action}

        </article>

    `;
}


// 04. RENDER ORDER COLUMNS

function renderColumn(id, items, emptyMessage) {

    $(id).innerHTML = items.length
        ? items.map(orderCard).join("")
        : `<div class="kitchen-empty">
               ${emptyMessage}
           </div>`;
}


function renderOrders() {

    const waiting = orders
        .filter(order => order.status === "PLACED")
        .sort((a, b) => a.orderId - b.orderId);

    const cooking = orders.filter(
        order => order.status === "COOKING"
    );

    const ready = orders.filter(
        order => order.status === "READY_FOR_PICKUP"
    );

    $("waitingCount").textContent = waiting.length;

    $("cookingCount").textContent = cooking.length;

    $("readyCount").textContent = ready.length;

    renderColumn(
        "waitingOrders",
        waiting,
        "No waiting orders."
    );

    renderColumn(
        "cookingOrders",
        cooking,
        "No orders being prepared."
    );

    renderColumn(
        "readyOrders",
        [...ready].reverse(),
        "No orders ready for pickup."
    );

    if (waiting.length) {

        const next = waiting[0];

        $("nextOrderText").textContent =
            "Order #" + next.orderId +
            " | " + next.itemName +
            " x " + next.quantity;

    } else {

        $("nextOrderText").textContent =
            "All caught up! Waiting for new orders.";
    }

    $("startNextButton").disabled =
        busy || !online || !waiting.length || cooking.length > 0;

    $("startNextButton").textContent =
        busy ? "Processing..." : "Start next order";
}


// 05. LOAD LIVE ORDERS

function refreshOrders() {

    if (pendingRefresh) {
        return pendingRefresh;
    }

    pendingRefresh = (async () => {

        try {

            const data = await api("/api/chef/orders");

            if (!Array.isArray(data)) {
                throw new Error("Invalid order list.");
            }

            orders = data;

            online = true;

            $("kitchenStatus").textContent =
                "Kitchen online";

            $("kitchenStatus").className =
                "connection-status online";

        } catch (error) {

            online = false;

            $("kitchenStatus").textContent =
                "Connection unavailable";

            $("kitchenStatus").className =
                "connection-status offline";

            console.error(error);

        } finally {

            renderOrders();
        }

    })().finally(() => {
        pendingRefresh = null;
    });

    return pendingRefresh;
}


// 06. NOTIFICATIONS

function showToast(message, error = false) {

    const toast = $("toast");

    toast.textContent = message;

    toast.classList.toggle("error", error);

    toast.hidden = false;

    clearTimeout(toastTimer);

    toastTimer = setTimeout(() => {
        toast.hidden = true;
    }, 4000);
}


// 07. PROCESS KITCHEN ACTION

async function processAction(url, message) {

    if (busy || !online) return;

    busy = true;

    renderOrders();

    try {

        if (pendingRefresh) {
            await pendingRefresh;
        }

        const order = await api(url, {
            method: "POST"
        });

        showToast(
            "Order #" + order.orderId + " " + message
        );

    } catch (error) {

        showToast(error.message, true);

    } finally {

        await refreshOrders();

        busy = false;

        renderOrders();
    }
}


// 08. START NEXT ORDER

$("startNextButton").addEventListener(
    "click",
    () => {

        processAction(
            "/api/chef/start",
            "is now cooking."
        );
    }
);


// 09. MARK ORDER AS READY

$("cookingOrders").addEventListener(
    "click",
    event => {

        const button =
            event.target.closest("[data-ready-id]");

        if (!button || busy) return;

        const id = Number(button.dataset.readyId);

        processAction(
            "/api/chef/ready/" + id,
            "is ready for pickup!"
        );
    }
);


// 10. AUTOMATIC SYNCHRONISATION

refreshOrders();

setInterval(() => {

    if (!document.hidden && !busy) {

        refreshOrders();
    }

}, 3000);


document.addEventListener(
    "visibilitychange",
    () => {

        if (!document.hidden && !busy) {

            refreshOrders();
        }
    }
);




// 11. CHEF ACCOUNT PROFILE

async function loadChefProfile() {

    try {

        const profile = await api("/api/auth/me");

        if (profile.role !== "CHEF") {
            throw new Error("Invalid staff role.");
        }

        $("chefName").textContent = profile.name;

        $("chefAvatar").textContent =
            profile.name.charAt(0).toUpperCase();

    } catch (error) {

        showToast(error.message, true);
    }
}

loadChefProfile();


// 12. SECURE CHEF LOGOUT

$("chefLogoutButton").addEventListener(
    "click",
    async () => {

        const button = $("chefLogoutButton");

        button.disabled = true;

        try {

            const tokenResponse = await fetch(
                "/api/auth/csrf",
                {
                    credentials: "same-origin",
                    cache: "no-store"
                }
            );

            if (!tokenResponse.ok) {
                throw new Error("Security token unavailable.");
            }

            const csrf = await tokenResponse.json();

            const response = await fetch("/logout", {
                method: "POST",
                credentials: "same-origin",
                headers: {
                    [csrf.headerName]: csrf.token
                }
            });

            if (!response.ok) {
                throw new Error("Logout failed.");
            }

            window.location.replace("/login?logout");

        } catch (error) {

            showToast(error.message, true);

            button.disabled = false;
        }
    }
);


