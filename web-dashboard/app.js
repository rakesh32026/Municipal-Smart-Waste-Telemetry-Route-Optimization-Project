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
    { collectionId: 101, binId: 2, driverId: 2, status: "DISPATCHED", notes: "High urgency pickup" },
    { collectionId: 102, binId: 4, driverId: 3, status: "REQUESTED", notes: "Promenade overflow" }
];

function escapeHtml(str) {
    return String(str ?? '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

document.addEventListener('DOMContentLoaded', () => {
    initAuthUI();
    loadBinsData();
    loadCollectionsData();
    loadDriversData();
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
            await Promise.all([loadBinsData(), loadCollectionsData(), loadDriversData()]);
            alert(`JWT Authentication Successful! Logged in as ${data.username} (${data.role})`);
        } else if (response.status >= 500) {
            fallbackMockLogin(username);
        } else {
            const errData = await response.json().catch(() => ({}));
            alert(`Login failed (${response.status}): ${errData.message || 'Invalid credentials'}`);
        }
    } catch (err) {
        fallbackMockLogin(username);
    }
}

function logout() {
    authToken = '';
    currentUser = null;
    localStorage.removeItem('ecoclean_token');
    localStorage.removeItem('ecoclean_user');
    initAuthUI();
}

function fallbackMockLogin(username, role = null, fullName = null) {
    const userRole = role || (username.includes('driver') ? 'DRIVER' : 'ADMIN');
    const userFullName = fullName || (userRole === 'DRIVER' ? (username.charAt(0).toUpperCase() + username.slice(1)) : "Eco Operator");
    authToken = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbiIsInJvbGUiOiJBRE1JTiJ9.mockJwtSignature2026";
    currentUser = { id: Math.floor(Math.random() * 500) + 10, username: username, role: userRole, fullName: userFullName };
    localStorage.setItem('ecoclean_token', authToken);
    localStorage.setItem('ecoclean_user', JSON.stringify(currentUser));
    initAuthUI();
    alert(`[Demo Mode] Simulated JWT Authentication for ${username} (${userRole})`);
}

async function handleRegister(e) {
    e.preventDefault();
    const username = document.getElementById('regUsername').value.trim();
    const password = document.getElementById('regPassword').value;
    const email = (document.getElementById('regEmail')?.value || '').trim() || `${username}@ecoclean.org`;
    const role = document.getElementById('regRole').value;
    const fullName = (document.getElementById('regFullName').value || '').trim() || username;

    let registeredDriver = {
        id: Math.floor(Math.random() * 800) + 10,
        username,
        email,
        role,
        fullName
    };

    try {
        const response = await fetch(`${GATEWAY_URL}/auth/register`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                ...(authToken ? { 'Authorization': `Bearer ${authToken}` } : {})
            },
            body: JSON.stringify({ username, password, email, role, fullName })
        });

        if (response.ok) {
            const data = await response.json();
            registeredDriver = {
                id: data.id || registeredDriver.id,
                username: data.username || username,
                email: data.email || email,
                role: data.role || role,
                fullName: data.fullName || fullName
            };
            authToken = data.token;
            currentUser = data;
            localStorage.setItem('ecoclean_token', authToken);
            localStorage.setItem('ecoclean_user', JSON.stringify(currentUser));
            initAuthUI();
            alert(`🎉 User "${username}" (${role}) registered successfully! JWT Token issued.`);
        } else if (response.status >= 500) {
            fallbackMockLogin(username, role, fullName);
        } else {
            const errData = await response.json().catch(() => ({}));
            alert(`Registration rejected (${response.status}): ${errData.message || 'Check input or permissions'}`);
            return;
        }
    } catch (err) {
        fallbackMockLogin(username, role, fullName);
    }

    if (role === 'DRIVER') {
        saveCustomDriver(registeredDriver);
    }
    await loadDriversData();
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
            <div class="bin-location"><i class="fa-solid fa-location-dot"></i> ${escapeHtml(bin.location)}</div>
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

    updateBinDropdowns(mockBins);
}

function updateBinDropdowns(bins) {
    if (!bins || bins.length === 0) return;

    const telemetrySelect = document.getElementById('telemetryBinSelect');
    if (telemetrySelect) {
        const prev = telemetrySelect.value;
        telemetrySelect.innerHTML = bins.map(b =>
            `<option value="${b.binId}">Bin #${b.binId} - ${escapeHtml(b.location)} (${Number(b.fillLevel).toFixed(1)}%)</option>`
        ).join('');
        if (prev && bins.some(b => String(b.binId) === String(prev))) {
            telemetrySelect.value = prev;
        }
    }

    const dispatchSelect = document.getElementById('dispatchBinSelect');
    if (dispatchSelect) {
        const prev = dispatchSelect.value;
        const prioritized = bins.filter(b => b.fillLevel >= 60.0);
        const list = prioritized.length > 0 ? prioritized : bins;
        dispatchSelect.innerHTML = list.map(b =>
            `<option value="${b.binId}">Bin #${b.binId} - ${escapeHtml(b.location)} (${Number(b.fillLevel).toFixed(1)}%)</option>`
        ).join('');
        if (prev && list.some(b => String(b.binId) === String(prev))) {
            dispatchSelect.value = prev;
        }
    }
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
    } catch (e) { }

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
    } catch (e) { }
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
    let backendUpdated = false;

    try {
        const res = await fetch(`${GATEWAY_URL}/collections/${collectionId}/status`, {
            method: 'PUT',
            headers: {
                'Content-Type': 'application/json',
                ...(authToken ? { 'Authorization': `Bearer ${authToken}` } : {})
            },
            body: JSON.stringify({ status: 'COMPLETED' })
        });
        if (res.ok) {
            const updated = await res.json();
            if (task) {
                Object.assign(task, updated);
            }
            backendUpdated = true;
        }
    } catch (e) {
        console.warn('Could not persist collection completion to gateway:', e);
    }

    if (task) {
        task.status = 'COMPLETED';
        if (backendUpdated) {
            await loadBinsData();
        } else {
            await emptyBinAction(task.binId);
        }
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
    } catch (e) { }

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
                <div class="step-loc">${escapeHtml(binObj.location)} (Bin #${escapeHtml(binId)})</div>
                <div style="font-size: 0.72rem; color: var(--text-muted);">Fill Level: ${binObj.fillLevel}% | Urgency: HIGH</div>
            </div>
        `;
        timeline.appendChild(step);
    });

    alert(`Transit Route calculated for Driver #${document.getElementById('routeDriverSelect').value}! Total distance: ${route.totalDistanceKm} km across ${binList.length} waypoints.`);
}

// Drivers Directory Handlers & State Persistence
const SEEDED_DRIVERS = [
    { id: 2, username: "driver1", fullName: "John EcoDriver", email: "driver1@ecoclean.org", role: "DRIVER" },
    { id: 3, username: "driver2", fullName: "Sarah CleanRoute", email: "driver2@ecoclean.org", role: "DRIVER" }
];

function getStoredDrivers() {
    try {
        const saved = localStorage.getItem('ecoclean_custom_drivers');
        return saved ? JSON.parse(saved) : [];
    } catch (e) {
        return [];
    }
}

function saveCustomDriver(driver) {
    const custom = getStoredDrivers();
    const existingIdx = custom.findIndex(d => d.username === driver.username || (d.id && d.id === driver.id));
    if (existingIdx >= 0) {
        custom[existingIdx] = driver;
    } else {
        custom.push(driver);
    }
    localStorage.setItem('ecoclean_custom_drivers', JSON.stringify(custom));
}

function removeCustomDriver(driverId, username) {
    let custom = getStoredDrivers();
    custom = custom.filter(d => d.id !== driverId && d.username !== username);
    localStorage.setItem('ecoclean_custom_drivers', JSON.stringify(custom));
    loadDriversData();
}

function toggleAddDriverForm() {
    const box = document.getElementById('quickAddDriverBox');
    if (!box) return;
    box.classList.toggle('hidden');
    if (!box.classList.contains('hidden')) {
        const input = document.getElementById('quickDriverUsername');
        if (input) input.focus();
    }
}

async function submitQuickAddDriver() {
    const username = (document.getElementById('quickDriverUsername')?.value || '').trim();
    const fullName = (document.getElementById('quickDriverFullName')?.value || '').trim() || username;
    const email = (document.getElementById('quickDriverEmail')?.value || '').trim() || `${username}@ecoclean.org`;
    const password = document.getElementById('quickDriverPassword')?.value || 'driver123';

    if (!username) {
        alert('Please enter a username for the driver.');
        document.getElementById('quickDriverUsername')?.focus();
        return;
    }

    let newDriver = {
        id: Math.floor(Math.random() * 800) + 10,
        username: username,
        fullName: fullName,
        email: email,
        role: 'DRIVER'
    };

    try {
        const res = await fetch(`${GATEWAY_URL}/auth/register`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                username: username,
                password: password,
                email: email,
                role: 'DRIVER',
                fullName: fullName
            })
        });

        if (res.ok) {
            const data = await res.json();
            newDriver.id = data.id || newDriver.id;
            newDriver.email = data.email || newDriver.email;
            newDriver.fullName = data.fullName || newDriver.fullName;
        }
    } catch (e) {
        console.warn("Gateway unreachable, saving driver locally:", e);
    }

    // Always persist to local custom drivers so it displays everywhere
    saveCustomDriver(newDriver);
    await loadDriversData();

    // Reset and hide form
    document.getElementById('quickDriverUsername').value = '';
    document.getElementById('quickDriverFullName').value = '';
    document.getElementById('quickDriverEmail').value = '';
    document.getElementById('quickAddDriverBox').classList.add('hidden');

    alert(`✅ Driver "${fullName}" (@${username}) registered successfully and is now active in the Municipal Fleet!`);
}

async function loadDriversData() {
    const container = document.getElementById('driversContainer');
    if (!container) return;

    let combinedDrivers = [];
    const customDrivers = getStoredDrivers();

    try {
        const response = await fetch(`${GATEWAY_URL}/auth/drivers`, {
            headers: authToken ? { 'Authorization': `Bearer ${authToken}` } : {}
        });
        if (response.ok) {
            const liveDrivers = await response.json();
            combinedDrivers = Array.isArray(liveDrivers) ? [...liveDrivers] : [];
            // Merge custom drivers if not already present
            customDrivers.forEach(cd => {
                if (!combinedDrivers.some(ld => ld.username === cd.username)) {
                    combinedDrivers.push(cd);
                }
            });
            renderDrivers(combinedDrivers);
            return combinedDrivers;
        }
    } catch (e) {
        console.warn("Could not fetch live drivers from Gateway, using fallback:", e);
    }

    // Fallback mode
    combinedDrivers = [...SEEDED_DRIVERS];
    customDrivers.forEach(cd => {
        if (!combinedDrivers.some(d => d.username === cd.username)) {
            combinedDrivers.push(cd);
        }
    });
    renderDrivers(combinedDrivers);
    return combinedDrivers;
}

function renderDrivers(drivers) {
    const container = document.getElementById('driversContainer');
    if (!container) return;
    container.innerHTML = '';

    if (!drivers || drivers.length === 0) {
        container.innerHTML = `<p style="font-size:0.8rem; color:var(--text-muted); text-align:center; padding:12px;">No municipal drivers registered yet.</p>`;
    } else {
        drivers.forEach(driver => {
            const isCustom = getStoredDrivers().some(cd => cd.username === driver.username);
            const item = document.createElement('div');
            item.className = 'driver-item';
            item.innerHTML = `
                <div class="driver-avatar"><i class="fa-solid fa-truck"></i></div>
                <div class="driver-info">
                    <span class="driver-name">${escapeHtml(driver.fullName || driver.username)}</span>
                    <span class="driver-meta">ID: #${escapeHtml(driver.id || '?')} | @${escapeHtml(driver.username)} | ${escapeHtml(driver.email || (driver.username + '@ecoclean.org'))}</span>
                </div>
                <div style="display:flex; align-items:center; gap:8px;">
                    <span class="driver-badge">${escapeHtml(driver.role || 'DRIVER')}</span>
                    ${isCustom ? `<button class="btn-icon" style="color:var(--text-muted); cursor:pointer;" onclick="removeCustomDriver(${Number(driver.id) || 0}, '${escapeHtml(driver.username)}')" title="Remove Driver"><i class="fa-solid fa-trash-can"></i></button>` : ''}
                </div>
            `;
            container.appendChild(item);
        });
    }

    // Dynamic dropdown updates across the dashboard
    updateDriverDropdowns(drivers);
}

function updateDriverDropdowns(drivers) {
    if (!drivers || drivers.length === 0) return;

    // 1. Dispatch Select in Driver Pickup Dispatch Board
    const dispatchSelect = document.getElementById('dispatchDriverSelect');
    if (dispatchSelect) {
        const prevVal = dispatchSelect.value;
        dispatchSelect.innerHTML = drivers.map(d =>
            `<option value="${d.id}">${d.fullName || d.username} (Driver #${d.id})</option>`
        ).join('');
        if (prevVal && drivers.some(d => String(d.id) === String(prevVal))) {
            dispatchSelect.value = prevVal;
        }
    }

    // 2. Route Select in Route Optimization Solver
    const routeSelect = document.getElementById('routeDriverSelect');
    if (routeSelect) {
        const prevVal = routeSelect.value;
        routeSelect.innerHTML = drivers.map(d =>
            `<option value="${d.id}">Driver #${d.id} (${d.fullName || d.username})</option>`
        ).join('');
        if (prevVal && drivers.some(d => String(d.id) === String(prevVal))) {
            routeSelect.value = prevVal;
        }
    }
}
