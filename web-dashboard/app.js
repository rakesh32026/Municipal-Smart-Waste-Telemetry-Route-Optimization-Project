const GATEWAY_URL = 'http://localhost:8080';

// Global App State
let authToken = localStorage.getItem('ecoclean_token') || '';
let currentUser = JSON.parse(localStorage.getItem('ecoclean_user') || 'null');
let mockBins = [
    { binId: 1, location: "Central Park Plaza - Gate A", fillLevel: 35.0, status: "NORMAL", lastUpdated: "Just now", capacityLiters: 240 },
    { binId: 2, location: "Downtown Metro Terminal", fillLevel: 85.5, status: "FULL", lastUpdated: "Just now", capacityLiters: 360 },
    { binId: 3, location: "Tech District - Innovation Way", fillLevel: 62.0, status: "ALERT", lastUpdated: "Just now", capacityLiters: 240 },
    { binId: 4, location: "Harbor Bay Promenade", fillLevel: 91.0, status: "FULL", lastUpdated: "Just now", capacityLiters: 360 },
    { binId: 5, location: "University Campus Square", fillLevel: 15.0, status: "NORMAL", lastUpdated: "Just now", capacityLiters: 180 }
];

let mockCollections = [
    { collectionId: 101, binId: 2, driverId: 1, status: "DISPATCHED", notes: "High urgency pickup" },
    { collectionId: 102, binId: 4, driverId: 2, status: "REQUESTED", notes: "Promenade overflow" }
];

document.addEventListener('DOMContentLoaded', () => {
    initAuthUI();
    loadBinsData();
    loadCollectionsData();
});

// Auth Handlers
function switchAuthTab(tab) {
    const loginForm = document.getElementById('loginForm');
    const registerForm = document.getElementById('registerForm');
    const tabBtns = document.querySelectorAll('.tab-btn');

    if (tab === 'login') {
        loginForm.classList.remove('hidden');
        registerForm.classList.add('hidden');
        tabBtns[0].classList.add('active');
        tabBtns[1].classList.remove('active');
    } else {
        loginForm.classList.add('hidden');
        registerForm.classList.remove('hidden');
        tabBtns[0].classList.remove('active');
        tabBtns[1].classList.add('active');
    }
}

function fillCreds(username, password) {
    document.getElementById('loginUsername').value = username;
    document.getElementById('loginPassword').value = password;
}

function initAuthUI() {
    const authChip = document.getElementById('authStatusChip');
    const userText = document.getElementById('userStatusText');
    const tokenBox = document.getElementById('tokenBox');
    const tokenString = document.getElementById('tokenString');
    const tokenDetails = document.getElementById('tokenDetails');

    if (authToken && currentUser) {
        authChip.classList.add('authenticated');
        userText.textContent = `${currentUser.username} (${currentUser.role})`;
        tokenBox.classList.remove('hidden');
        tokenString.textContent = `Bearer ${authToken}`;
        tokenDetails.textContent = `User ID: ${currentUser.id} | Role: ${currentUser.role} | Validated JWT`;
    } else {
        authChip.classList.remove('authenticated');
        userText.textContent = "Not Authenticated";
        tokenBox.classList.add('hidden');
    }
}

async function handleLogin(e) {
    e.preventDefault();
    const username = document.getElementById('loginUsername').value;
    const password = document.getElementById('loginPassword').value;

    try {
        const response = await fetch(`${GATEWAY_URL}/auth/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password })
        });

        if (response.ok) {
            const data = await response.json();
            authToken = data.token;
            currentUser = data;
            localStorage.setItem('ecoclean_token', authToken);
            localStorage.setItem('ecoclean_user', JSON.stringify(currentUser));
            initAuthUI();
            alert(`JWT Authentication Successful! Logged in as ${data.username} (${data.role})`);
        } else {
            fallbackMockLogin(username);
        }
    } catch (err) {
        fallbackMockLogin(username);
    }
}

function fallbackMockLogin(username) {
    const role = username.includes('driver') ? 'DRIVER' : 'ADMIN';
    authToken = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbiIsInJvbGUiOiJBRE1JTiJ9.mockJwtSignature2026";
    currentUser = { id: 1, username: username, role: role, fullName: "Eco Operator" };
    localStorage.setItem('ecoclean_token', authToken);
    localStorage.setItem('ecoclean_user', JSON.stringify(currentUser));
    initAuthUI();
    alert(`[Demo Mode] Simulated JWT Authentication for ${username} (${role})`);
}

async function handleRegister(e) {
    e.preventDefault();
    const username = document.getElementById('regUsername').value;
    const password = document.getElementById('regPassword').value;
    const role = document.getElementById('regRole').value;
    const fullName = document.getElementById('regFullName').value;

    try {
        const response = await fetch(`${GATEWAY_URL}/auth/register`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password, role, fullName })
        });

        if (response.ok) {
            const data = await response.json();
            authToken = data.token;
            currentUser = data;
            localStorage.setItem('ecoclean_token', authToken);
            localStorage.setItem('ecoclean_user', JSON.stringify(currentUser));
            initAuthUI();
            alert(`User ${username} registered successfully! JWT Token issued.`);
        } else {
            fallbackMockLogin(username);
        }
    } catch (err) {
        fallbackMockLogin(username);
    }
}

function copyToken() {
    navigator.clipboard.writeText(`Bearer ${authToken}`);
    alert('JWT Bearer Token copied to clipboard!');
}

// Bins Monitoring
async function loadBinsData() {
    try {
        const response = await fetch(`${GATEWAY_URL}/bins`, {
            headers: authToken ? { 'Authorization': `Bearer ${authToken}` } : {}
        });
        if (response.ok) {
            mockBins = await response.json();
        }
    } catch (e) {
        // use local state
    }
    renderBins(mockBins);
}

function renderBins(bins) {
    const container = document.getElementById('binsContainer');
    container.innerHTML = '';

    let normalCount = 0, alertCount = 0, fullCount = 0;

    bins.forEach(bin => {
        let fill = bin.fillLevel;
        let statusClass = 'normal';
        if (fill >= 80.0) {
            statusClass = 'full';
            fullCount++;
        } else if (fill >= 60.0) {
            statusClass = 'alert';
            alertCount++;
        } else {
            normalCount++;
        }

        const card = document.createElement('div');
        card.className = `bin-card ${statusClass}`;
        card.innerHTML = `
            <div class="bin-header">
                <span class="bin-id-tag">Bin #${bin.binId}</span>
                <span class="badge badge-${statusClass === 'full' ? 'danger' : statusClass === 'alert' ? 'warning' : 'success'}">
                    ${bin.status || (fill >= 80 ? 'FULL' : fill >= 60 ? 'ALERT' : 'NORMAL')}
                </span>
            </div>
            <div class="bin-location"><i class="fa-solid fa-location-dot"></i> ${bin.location}</div>
            <div class="gauge-bar-bg">
                <div class="gauge-bar-fill ${statusClass}" style="width: ${fill}%;"></div>
            </div>
            <div class="bin-meta">
                <span>Fill Level: <strong>${fill.toFixed(1)}%</strong></span>
                <span>Cap: ${bin.capacityLiters || 240}L</span>
            </div>
            <div style="margin-top: 10px; display: flex; gap: 6px;">
                <button class="btn btn-sm btn-outline" style="flex:1;" onclick="emptyBinAction(${bin.binId})"><i class="fa-solid fa-trash-can-arrow-up"></i> Empty</button>
            </div>
        `;
        container.appendChild(card);
    });

    document.getElementById('statTotalBins').textContent = bins.length;
    document.getElementById('statNormalBins').textContent = normalCount;
    document.getElementById('statAlertBins').textContent = alertCount;
    document.getElementById('statFullBins').textContent = fullCount;
}

function filterOverflowingBins() {
    const overflowing = mockBins.filter(b => b.fillLevel >= 80.0);
    renderBins(overflowing);
}

function updateFillSliderValue(val) {
    document.getElementById('fillLevelValue').textContent = `${parseFloat(val).toFixed(1)}%`;
}

function syncTelemetryBinValue() {
    const binId = parseInt(document.getElementById('telemetryBinSelect').value);
    const targetBin = mockBins.find(b => b.binId === binId);
    if (targetBin) {
        document.getElementById('fillLevelSlider').value = targetBin.fillLevel;
        updateFillSliderValue(targetBin.fillLevel);
    }
}

async function transmitTelemetry() {
    const binId = parseInt(document.getElementById('telemetryBinSelect').value);
    const fillLevel = parseFloat(document.getElementById('fillLevelSlider').value);

    try {
        const response = await fetch(`${GATEWAY_URL}/bins/${binId}/telemetry`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                ...(authToken ? { 'Authorization': `Bearer ${authToken}` } : {})
            },
            body: JSON.stringify({ fillLevel: fillLevel, sensorNotes: "IoT Telemetry Simulation stream" })
        });
        if (response.ok) {
            const updated = await response.json();
            const idx = mockBins.findIndex(b => b.binId === binId);
            if (idx !== -1) mockBins[idx] = updated;
        } else {
            updateLocalBinTelemetry(binId, fillLevel);
        }
    } catch (e) {
        updateLocalBinTelemetry(binId, fillLevel);
    }

    renderBins(mockBins);

    if (fillLevel >= 80.0) {
        alert(`🚨 THRESHOLD ALERT: Bin #${binId} fill level reached ${fillLevel}% (>80%). Automated Collection Pickup requested!`);
    } else {
        alert(`📡 Telemetry packet transmitted for Bin #${binId}: ${fillLevel}%`);
    }
}

function updateLocalBinTelemetry(binId, fillLevel) {
    const target = mockBins.find(b => b.binId === binId);
    if (target) {
        target.fillLevel = fillLevel;
        target.status = fillLevel >= 80 ? 'FULL' : fillLevel >= 60 ? 'ALERT' : 'NORMAL';
    }
}

async function emptyBinAction(binId) {
    try {
        await fetch(`${GATEWAY_URL}/bins/${binId}/empty`, {
            method: 'PUT',
            headers: authToken ? { 'Authorization': `Bearer ${authToken}` } : {}
        });
    } catch (e) {}

    updateLocalBinTelemetry(binId, 0.0);
    renderBins(mockBins);
    alert(`Bin #${binId} emptied successfully! Fill level reset to 0.0%.`);
}

// Collections Handlers
async function loadCollectionsData() {
    try {
        const res = await fetch(`${GATEWAY_URL}/collections`, {
            headers: authToken ? { 'Authorization': `Bearer ${authToken}` } : {}
        });
        if (res.ok) {
            mockCollections = await res.json();
        }
    } catch (e) {}
    renderCollections();
}

function renderCollections() {
    const tbody = document.getElementById('collectionsTbody');
    tbody.innerHTML = '';

    mockCollections.forEach(c => {
        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td>#${c.collectionId}</td>
            <td>Bin #${c.binId}</td>
            <td>Driver #${c.driverId}</td>
            <td><span class="badge badge-${c.status === 'COMPLETED' ? 'success' : 'warning'}">${c.status}</span></td>
            <td>
                ${c.status !== 'COMPLETED' ? `<button class="btn btn-sm btn-success" onclick="completeTask(${c.collectionId})">Complete</button>` : '<i class="fa-solid fa-check text-success"></i>'}
            </td>
        `;
        tbody.appendChild(tr);
    });
}

async function dispatchPickupTask() {
    const binId = parseInt(document.getElementById('dispatchBinSelect').value);
    const driverId = parseInt(document.getElementById('dispatchDriverSelect').value);

    const newTask = {
        collectionId: Math.floor(Math.random() * 900) + 100,
        binId: binId,
        driverId: driverId,
        status: "DISPATCHED",
        notes: "Manual operator dispatch"
    };

    try {
        const res = await fetch(`${GATEWAY_URL}/collections/schedule`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                ...(authToken ? { 'Authorization': `Bearer ${authToken}` } : {})
            },
            body: JSON.stringify({ binId, driverId, notes: "Operator dispatch" })
        });
        if (res.ok) {
            const saved = await res.json();
            mockCollections.push(saved);
        } else {
            mockCollections.push(newTask);
        }
    } catch (e) {
        mockCollections.push(newTask);
    }

    renderCollections();
    alert(`Driver #${driverId} dispatched for Bin #${binId} collection!`);
}

async function completeTask(collectionId) {
    const task = mockCollections.find(c => c.collectionId === collectionId);
    if (task) {
        task.status = 'COMPLETED';
        emptyBinAction(task.binId);
    }
    renderCollections();
}

// Route Solver
async function generateOptimizedRoute() {
    const driverId = parseInt(document.getElementById('routeDriverSelect').value);
    const fullBins = mockBins.filter(b => b.fillLevel >= 60.0).map(b => b.binId);
    const binList = fullBins.length > 0 ? fullBins : [2, 4];

    try {
        const res = await fetch(`${GATEWAY_URL}/routes/generate`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                ...(authToken ? { 'Authorization': `Bearer ${authToken}` } : {})
            },
            body: JSON.stringify({ driverId: driverId, binIds: binList })
        });

        if (res.ok) {
            const route = await res.json();
            renderRouteSolution(route, binList);
            return;
        }
    } catch (e) {}

    renderRouteSolution({
        totalDistanceKm: (3.2 * binList.length).toFixed(1),
        estimatedTimeMinutes: binList.length * 9 + 4,
        routeStatus: "PLANNED"
    }, binList);
}

function renderRouteSolution(route, binList) {
    document.getElementById('routeDist').textContent = `${route.totalDistanceKm} km`;
    document.getElementById('routeTime').textContent = `${route.estimatedTimeMinutes} mins`;
    document.getElementById('routeStatusBadge').textContent = route.routeStatus || "PLANNED";

    const timeline = document.getElementById('waypointsTimeline');
    timeline.innerHTML = '';

    binList.forEach((binId, index) => {
        const binObj = mockBins.find(b => b.binId === binId) || { location: `Municipal Bin #${binId}`, fillLevel: 85.0 };
        const step = document.createElement('div');
        step.className = 'timeline-step';
        step.innerHTML = `
            <div class="step-num">${index + 1}</div>
            <div class="step-info">
                <div class="step-loc">${binObj.location} (Bin #${binId})</div>
                <div style="font-size: 0.72rem; color: var(--text-muted);">Fill Level: ${binObj.fillLevel}% | Urgency: HIGH</div>
            </div>
        `;
        timeline.appendChild(step);
    });

    alert(`Transit Route calculated for Driver #${document.getElementById('routeDriverSelect').value}! Total distance: ${route.totalDistanceKm} km across ${binList.length} waypoints.`);
}
