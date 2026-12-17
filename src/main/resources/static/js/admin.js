"use strict";

const $ = id => document.getElementById(id);

let menu = [];
let orders = [];
let refreshing = false;
let toastTimer;

const money = value =>
    new Intl.NumberFormat("en-IN", {
        style: "currency",
        currency: "INR"
    }).format(value);

const foodImages = {
    "Masala Dosa": "/images/masala-dosa.jpg",
    "Idli": "/images/idli.jpg",
    "Dosa Combo": "/images/dosa-combo.jpg"
};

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

async function api(url) {

    const response = await fetch(url, {
        cache: "no-store"
    });

    if (!response.ok) {
        throw new Error("Backend connection failed.");
    }

    return response.json();
}


// 02. BUSINESS STATISTICS

function renderStatistics() {

    const revenue = orders.reduce(
        (sum, order) =>
            sum + Number(order.totalAmount), 0
    );

    const stock = menu.reduce(
        (sum, item) =>
            sum + Number(item.stock), 0
    );

    const prepared = orders.filter(
        order => order.status === "READY_FOR_PICKUP"
    ).length;

    $("totalRevenue").textContent = money(revenue);

    $("totalOrders").textContent = orders.length;

    $("availableStock").textContent = stock;

    $("preparedOrders").textContent = prepared;
}


// 03. FOOD DEMAND ANALYTICS

function renderFoodDemand() {

    const demand = menu.map(item => ({

        name: item.name,

        quantity: orders
            .filter(order => order.itemName === item.name)
            .reduce(
                (sum, order) =>
                    sum + Number(order.quantity), 0
            )

    })).sort((a, b) => b.quantity - a.quantity);

    const maximum = Math.max(
        1,
        ...demand.map(item => item.quantity)
    );

    $("foodDemandChart").innerHTML = demand.map(item => `

        <div class="demand-row">

            <div class="demand-label">

                <span>${escapeHTML(item.name)}</span>

                <span>${item.quantity} ordered</span>

            </div>

            <div class="demand-track">

                <div class="demand-fill"
                     style="width:${item.quantity / maximum * 100}%">
                </div>

            </div>

        </div>

    `).join("") || "No menu items available.";
}


// 04. KITCHEN ACTIVITY

function renderActivity() {

    const stages = [

        {
            label: "Waiting orders",
            status: "PLACED",
            css: "waiting"
        },

        {
            label: "Cooking now",
            status: "COOKING",
            css: "cooking"
        },

        {
            label: "Ready for pickup",
            status: "READY_FOR_PICKUP",
            css: "ready"
        }

    ];

    $("activityChart").innerHTML = stages.map(stage => {

        const count = orders.filter(
            order => order.status === stage.status
        ).length;

        return `

            <div class="activity-row">

                <div class="activity-dot ${stage.css}">
                </div>

                <span>${stage.label}</span>

                <strong>${count}</strong>

            </div>

        `;

    }).join("");
}


// 05. INVENTORY MONITORING

function renderInventory() {

    const lowStock = menu.filter(
        item => item.stock <= 3
    ).length;

    const alert = $("stockAlert");

    alert.textContent = lowStock > 0
        ? lowStock + " item(s) need attention"
        : "All stock levels healthy";

    alert.className = lowStock > 0
        ? "inventory-alert warning"
        : "inventory-alert";

    $("inventoryTable").innerHTML = menu.map(item => {

        const status = item.stock <= 0
            ? "Sold out"
            : item.stock <= 3
                ? "Low stock"
                : "Available";

        const css = item.stock <= 0
            ? "soldout"
            : item.stock <= 3
                ? "low"
                : "healthy";

        return `

            <tr>

                <td>

                    <div class="table-food">

                        ${foodImages[item.name] ? `
                            <img src="${foodImages[item.name]}"
                                 alt=""
                                 loading="lazy">
                        ` : ""}

                        <span>${escapeHTML(item.name)}</span>

                    </div>

                </td>

                <td>${escapeHTML(item.category)}</td>

                <td>${money(item.price)}</td>

                <td>${item.stock} units <button type="button" class="primary-button" onclick="restockItem(${Number(item.id)})">Restock</button></td>

                <td>

                    <span class="admin-badge ${css}">
                        ${status}
                    </span>

                </td>

            </tr>

        `;

    }).join("") || `
        <tr>
            <td colspan="5">No inventory available.</td>
        </tr>
    `;
}


// 06. ORDER HISTORY

function renderTransactions() {

    const statuses = {

        PLACED: {
            label: "Waiting",
            css: "waiting"
        },

        COOKING: {
            label: "Cooking",
            css: "cooking"
        },

        READY_FOR_PICKUP: {
            label: "Ready for pickup",
            css: "ready"
        }

    };

    $("transactionsTable").innerHTML =
        [...orders].reverse().map(order => {

            const status = statuses[order.status] || {
                label: order.status,
                css: ""
            };

            return `

                <tr>

                    <td>#${order.orderId}</td>

                    <td>${escapeHTML(order.itemName)}</td>

                    <td>${order.quantity}</td>

                    <td>${money(order.totalAmount)}</td>

                    <td>

                        <span class="admin-badge ${status.css}">
                            ${escapeHTML(status.label)}
                        </span>

                    </td>

                </tr>

            `;

        }).join("") || `

            <tr>

                <td colspan="5" class="admin-empty">
                    No transactions recorded yet.
                </td>

            </tr>

        `;

    $("exportButton").disabled = orders.length === 0;
}


// 07. CSV REPORT EXPORT

function csvCell(value) {

    let text = String(value ?? "");

    if (/^[\s]*[=+\-@]/.test(text) ||
        /^[\t\r\n]/.test(text)) {
        text = "'" + text;
    }

    return '"' + text.replace(/"/g, '""') + '"';
}

$("exportButton").addEventListener("click", () => {

    const rows = [

        [
            "Order ID",
            "Food Item",
            "Quantity",
            "Amount INR",
            "Status"
        ],

        ...orders.map(order => [

            order.orderId,
            order.itemName,
            order.quantity,
            order.totalAmount,
            order.status

        ])

    ];

    const csv = rows.map(
        row => row.map(csvCell).join(",")
    ).join("\r\n");

    const blob = new Blob(
        ["\uFEFF", csv],
        { type: "text/csv;charset=utf-8;" }
    );

    const url = URL.createObjectURL(blob);

    const link = document.createElement("a");

    link.href = url;

    link.download =
        "SkipQ-Order-Report-" +
        new Date().toISOString().slice(0, 10) +
        ".csv";

    document.body.appendChild(link);

    link.click();

    link.remove();

    setTimeout(() => URL.revokeObjectURL(url), 1000);

    showToast("Order report exported successfully.");
});


// 08. NOTIFICATIONS

function showToast(message) {

    const toast = $("toast");

    toast.textContent = message;

    toast.hidden = false;

    clearTimeout(toastTimer);

    toastTimer = setTimeout(() => {
        toast.hidden = true;
    }, 4000);
}


// 09. DATE DISPLAY

function updateDate() {

    $("adminDate").textContent =
        new Date().toLocaleDateString("en-IN", {

            weekday: "long",
            day: "numeric",
            month: "long",
            year: "numeric"

        });
}


// 10. AUTOMATIC SYNCHRONISATION

async function refreshDashboard() {

    if (refreshing) return;

    refreshing = true;

    try {

        const [menuData, orderData] = await Promise.all([

            api("/api/admin/menu"),
            api("/api/admin/orders")

        ]);

        menu = menuData;
        orders = orderData;

        renderStatistics();

        renderFoodDemand();

        renderActivity();

        renderInventory();

        renderTransactions();

        updateDate();

        $("adminStatus").textContent =
            "System online";

        $("adminStatus").className =
            "connection-status online";

        $("lastUpdated").textContent =
            "Last updated: " +
            new Date().toLocaleTimeString("en-IN");

    } catch (error) {

        $("adminStatus").textContent =
            "Connection unavailable";

        $("adminStatus").className =
            "connection-status offline";

        $("lastUpdated").textContent =
            "Connection failed. Data may be outdated.";

        $("exportButton").disabled = true;

        console.error(error);

    } finally {

        refreshing = false;
    }
}


// 11. START APPLICATION

updateDate();

refreshDashboard();

setInterval(() => {

    if (!document.hidden) {
        refreshDashboard();
    }

}, 5000);

document.addEventListener("visibilitychange", () => {

    if (!document.hidden) {
        refreshDashboard();
    }

});



document.getElementById("adminLogout").addEventListener("click", async () => {

    try {
        const csrf = await api("/api/auth/csrf");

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
        showToast("Logout failed. Please try again.");
    }
});



async function restockItem(id) {

    const input = prompt("Enter additional stock quantity:");

    if (input === null) return;

    const quantity = Number(input);

    if (!Number.isInteger(quantity) ||
        quantity < 1 || quantity > 1000) {

        alert("Enter a quantity between 1 and 1000.");
        return;
    }

    try {

        const csrf = await api("/api/auth/csrf");

        const response = await fetch("/api/admin/restock/" + id, {
            method: "POST",
            credentials: "same-origin",
            headers: {
                "Content-Type": "application/json",
                [csrf.headerName]: csrf.token
            },
            body: JSON.stringify({ quantity })
        });

        if (!response.ok) {
            throw new Error("Restocking failed.");
        }

        showToast("Stock updated successfully.");

        await refreshDashboard();

    } catch (error) {

        alert(error.message);
    }
}

