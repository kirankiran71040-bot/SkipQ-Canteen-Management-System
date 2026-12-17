"use strict";

const $ = id => document.getElementById(id);

let menu = [];
let category = "All";
let selectedItem = null;
let quantity = 1;
let submitting = false;
let refreshing = false;
let toastTimer;

const foodImages = {
    "Masala Dosa": "/images/masala-dosa.jpg",
    "Idli": "/images/idli.jpg",
    "Dosa Combo": "/images/dosa-combo.jpg"
};

const descriptions = {
    "Masala Dosa": "A crispy South Indian favourite.",
    "Idli": "Soft, steamed and comforting.",
    "Dosa Combo": "A satisfying campus meal."
};

const money = value =>
    new Intl.NumberFormat("en-IN", {
        style: "currency",
        currency: "INR"
    }).format(value);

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


// 01. BACKEND CONNECTION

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

        throw new Error("Session expired. Please log in.");
    }

    if (response.status === 403) {
        throw new Error("Access denied. Please refresh and try again.");
    }

    const contentType =
        response.headers.get("content-type") || "";

    const data = contentType.includes("application/json")
        ? await response.json()
        : {};

    if (!response.ok) {
        throw new Error(
            data.error || data.message || "Request failed."
        );
    }

    return data;
}

// 02. FOOD MENU

async function loadMenu() {

    menu = await api("/api/menu");

    renderMenu();
}

function renderMenu() {

    const search =
        $("searchInput").value.trim().toLowerCase();

    const filtered = menu.filter(item => {

        const matchesCategory =
            category === "All" ||
            item.category === category;

        const matchesSearch =
            item.name.toLowerCase().includes(search);

        return matchesCategory && matchesSearch;
    });

    if (!filtered.length) {

        $("foodGrid").innerHTML = `
            <div class="empty-state">
                No matching food items found.
            </div>
        `;

        return;
    }

    $("foodGrid").innerHTML = filtered.map(item => `

        <article class="food-card
            ${item.stock <= 0 ? "sold-out" : ""}">

            <div class="food-image">

                <img
                    src="${foodImages[item.name] || "/images/food.jpg"}"
                    alt="${escapeHTML(item.name)}"
                    loading="lazy">

                <span class="food-tag">
                    ${escapeHTML(item.category)}
                </span>

            </div>

            <div class="food-content">

                <h3>${escapeHTML(item.name)}</h3>

                <div class="food-meta">

                    <span>${item.prepTime} min prep</span>

                    <span class="${item.stock <= 3
                        ? "stock-low" : ""}">

                        ${item.stock <= 0
                            ? "Sold out"
                            : item.stock + " available"}

                    </span>

                </div>

                <p class="food-description">
                    ${escapeHTML(descriptions[item.name] || "")}
                </p>

                <div class="food-bottom">

                    <span class="food-price">
                        ${money(item.price)}
                    </span>

                    <button
                        type="button"
                        class="add-button"
                        data-item-id="${item.id}"
                        aria-label="Order ${escapeHTML(item.name)}"
                        ${item.stock <= 0 ? "disabled" : ""}>
                        +
                    </button>

                </div>

            </div>

        </article>

    `).join("");

    $("foodGrid").querySelectorAll("img").forEach(img => {
        img.addEventListener("error", () => {
            img.hidden = true;
        }, { once: true });
    });

}


// 03. WALLET

async function loadWallet() {

    const wallet = await api("/api/wallet");

    $("walletBalance").textContent =
        money(wallet.balance);
}


// 04. SEARCH AND FILTERS

$("searchInput").addEventListener(
    "input",
    renderMenu
);

document.querySelectorAll(".category").forEach(button => {

    button.addEventListener("click", () => {

        category = button.dataset.category;

        document.querySelectorAll(".category")
            .forEach(btn => {

                btn.classList.toggle(
                    "active", btn === button
                );

                btn.setAttribute(
                    "aria-pressed",
                    String(btn === button)
                );
            });

        renderMenu();
    });

});


// 05. ORDER DIALOG

$("foodGrid").addEventListener("click", event => {

    const button = event.target.closest("[data-item-id]");

    if (button) {
        openOrder(Number(button.dataset.itemId));
    }
});

function openOrder(id) {

    selectedItem = menu.find(item => item.id === id);

    if (!selectedItem || selectedItem.stock <= 0) {
        return;
    }

    quantity = 1;

    $("orderForm").reset();

    $("selectedName").textContent =
        selectedItem.name;

    $("selectedPrice").textContent =
        money(selectedItem.price) + " per item";

    $("selectedImage").hidden = false;

    $("selectedImage").onerror = () => {
        $("selectedImage").hidden = true;
    };

    $("selectedImage").src =
        foodImages[selectedItem.name] || "/images/food.jpg";

    $("selectedImage").alt = selectedItem.name;

    $("orderError").textContent = "";

    updateTotal();

    $("orderDialog").showModal();
}

$("closeDialog").addEventListener("click", () => {

    if (!submitting) {
        $("orderDialog").close();
    }
});

$("orderDialog").addEventListener("cancel", event => {

    if (submitting) {
        event.preventDefault();
    }
});


// 06. QUANTITY AND PRICE

$("increaseQty").addEventListener("click", () => {

    if (!submitting &&
        selectedItem &&
        quantity < selectedItem.stock) {

        quantity++;

        updateTotal();
    }
});

$("decreaseQty").addEventListener("click", () => {

    if (!submitting && quantity > 1) {

        quantity--;

        updateTotal();
    }
});

function updateTotal() {

    if (!selectedItem) return;

    let total = selectedItem.price * quantity;

    // Match the existing Java combo discount.

    if (selectedItem.category === "Combo" &&
        quantity >= 3) {

        total *= 0.95;
    }

    $("quantity").textContent = quantity;

    $("orderTotal").textContent = money(total);

    $("decreaseQty").disabled =
        submitting || quantity <= 1;

    $("increaseQty").disabled =
        submitting || quantity >= selectedItem.stock;
}


// 07. PLACE ORDER

$("orderForm").addEventListener("submit", async event => {

    event.preventDefault();

    if (submitting || !selectedItem) return;

    submitting = true;

    const button = $("placeOrderButton");

    button.disabled = true;

    button.textContent = "Placing order...";

    $("orderError").textContent = "";

    updateTotal();

    try {

        const spice = document.querySelector(
            'input[name="spice"]:checked'
        ).value;

        const order = await api("/api/orders", {

            method: "POST",

            headers: {
                "Content-Type": "application/json"
            },

            body: JSON.stringify({
                itemName: selectedItem.name,
                quantity: quantity,
                spiceLevel: spice
            })
        });

        $("orderDialog").close();

        showToast(
            "Order #" + order.orderId + " placed successfully!"
        );

        await refreshAll();

        $("orders").scrollIntoView({
            behavior: "smooth"
        });

    } catch (error) {

        $("orderError").textContent = error.message;

    } finally {

        submitting = false;

        button.disabled = false;

        button.textContent = "Place order";

        updateTotal();
    }
});


// 08. LIVE ORDER TRACKING

async function loadOrders() {

    const orders = await api("/api/orders");

    if (!orders.length) {

        $("ordersGrid").innerHTML = `
            <div class="empty-state">
                No orders yet.
                Your next delicious break starts here.
            </div>
        `;

        return;
    }

    $("ordersGrid").innerHTML =
        [...orders].reverse().map(order => {

            const stage = {
                PLACED: 0,
                COOKING: 1,
                READY_FOR_PICKUP: 2
            }[order.status] ?? 0;

            const statusText = [
                "Order placed",
                "Cooking",
                "Ready for pickup"
            ][stage];

            const statusClass = [
                "placed", "cooking", "ready"
            ][stage];

            return `

                <article class="order-card">

                    <div class="order-card-header">

                        <span class="order-id">
                            ORDER #${order.orderId}
                        </span>

                        <span class="order-status ${statusClass}">
                            ${statusText}
                        </span>

                    </div>

                    <h3>${escapeHTML(order.itemName)}</h3>

                    <p>
                        Quantity: ${order.quantity}
                        &middot;
                        ${money(order.totalAmount)}
                    </p>

                    <div class="order-progress">

                        ${["Placed", "Cooking", "Pickup"]
                            .map((label, index) => `

                                <div class="progress-step
                                    ${index < stage ||
                                      (stage === 2 && index === 2)
                                        ? "completed"
                                        : index === stage
                                            ? "current" : ""}">

                                    ${label}

                                </div>

                            `).join("")}

                    </div>

                    <p class="food-description">

                        ${stage === 2
                            ? "Your food is ready. Head to the counter!"
                            : stage === 1
                                ? "The kitchen is preparing your food."
                                : "Your order is in the kitchen queue."}

                    </p>

                </article>

            `;

        }).join("");
}


// 09. NOTIFICATIONS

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


// 10. AUTOMATIC REFRESH

async function refreshAll() {

    if (refreshing) return;

    refreshing = true;

    try {

        await Promise.all([
            loadMenu(),
            loadWallet(),
            loadOrders()
        ]);

        $("connectionStatus").textContent =
            "Connected to kitchen";

        $("connectionStatus").className =
            "connection-status online";

    } catch (error) {

        $("connectionStatus").textContent =
            "Connection unavailable";

        $("connectionStatus").className =
            "connection-status offline";

        console.error(error);

    } finally {

        refreshing = false;
    }
}


// 11. NAVIGATION

document.querySelectorAll(".nav-links a").forEach(link => {

    link.addEventListener("click", () => {

        document.querySelectorAll(".nav-links a")
            .forEach(item => {

                item.classList.toggle(
                    "active", item === link
                );
            });
    });
});


// 12. START APPLICATION

refreshAll();

setInterval(() => {

    if (!document.hidden) {
        refreshAll();
    }

}, 5000);

document.addEventListener("visibilitychange", () => {

    if (!document.hidden) {
        refreshAll();
    }
});



// 13. STUDENT ACCOUNT

async function loadStudentProfile() {

    try {

        const student = await api("/api/auth/me");

        $("studentName").textContent = student.name;

        $("studentAvatar").textContent =
            student.name.trim().charAt(0).toUpperCase() || "S";

    } catch (error) {

        console.error("Profile unavailable:", error);
    }
}

$("logoutButton").addEventListener("click", async () => {

    const button = $("logoutButton");

    button.disabled = true;
    button.textContent = "Logging out...";

    try {

        await api("/logout", {
            method: "POST"
        });

        window.location.replace("/login?logout");

    } catch (error) {

        showToast(error.message, true);

        button.disabled = false;
        button.textContent = "Logout";
    }
});

loadStudentProfile();

