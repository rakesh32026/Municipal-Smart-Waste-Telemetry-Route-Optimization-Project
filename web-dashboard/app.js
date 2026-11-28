let binsState = [];
let collectionsState = [];
let driversState = [];
let routesState = [];
let showingOverflowOnly = false;
let selectedRouteId = null;
let selectedDispatchBinIds = new Set();

const PAGE_TITLES = {
    home: ['<i class="fa-solid fa-key"></i> Portal &amp; Auth Server (:8081)', 'Sign in, manage JWT tokens, view driver roster, and inspect role permissions'],
    bins: ['<i class="fa-solid fa-dumpster"></i> Bin Monitoring Server (:8082)', 'Real-time ultrasonic fill telemetry, overflow alerts, and bin lifecycle'],
    collections: ['<i class="fa-solid fa-truck-pickup"></i> Collection Server (:8083)', 'Assign multiple bins by fill percentage to drivers and manage pickup tasks'],
    routes: ['<i class="fa-solid fa-route"></i> Route Optimization Server (:8084)', 'Review allocated driver bins, trigger Haversine TSP routes, and collect stops'],
    gateway: ['<i class="fa-solid fa-diagram-project"></i> Eureka &amp; API Gateway (:8761 / :8080)', 'Service discovery diagnostics, routing mode, and live RBAC verification']
};

document.addEventListener('DOMContentLoaded', async () => {
    const page = document.body.dataset.page || 'home';
    const [title, subtitle] = PAGE_TITLES[page] || PAGE_TITLES.home;
    window.onPageRefresh = () => initCurrentPage();
    renderShell(page, title, subtitle);
    await initCurrentPage();
});

async function initCurrentPage() {
    const page = document.body.dataset.page || 'home';
    const [title, subtitle] = PAGE_TITLES[page] || PAGE_TITLES.home;
    renderShell(page, title, subtitle);
    await checkGatewayAndAuthHealth();

    if (page === 'home') await initHomePage();
    else if (page === 'bins') await initBinsPage();
    else if (page === 'collections') await initCollectionsPage();
    else if (page === 'routes') await initRoutesPage();
    else if (page === 'gateway') await loadGatewayPageData();
}

function applyAdminVisibility(root = document) {
    const admin = isAdmin();
    root.querySelectorAll('.admin-only-el').forEach(el => {
        el.classList.toggle('hidden', !admin);
    });
}

// ==================== PAGE 1: HOME & AUTH SERVER (:8081) ====================
async function initHomePage() {
    const badge = document.getElementById('target-badge-auth');
    if (badge) badge.textContent = getTargetLabel('auth', '/auth');

    const tokenBox = document.getElementById('tokenBox');
    const tokenString = document.getElementById('tokenString');
    const tokenDetails = document.getElementById('tokenDetails');

    if (isAuthenticated()) {
        tokenBox?.classList.remove('hidden');
        if (tokenString) tokenString.textContent = `Bearer ${authToken}`;
        const identity = isDriver() ? formatDriverIdentity(currentUser) : `${currentUser.username} (${getUserRole()})`;
        if (tokenDetails) tokenDetails.textContent = `Identity: ${identity} | Role: ${getUserRole()}`;
    } else {
        tokenBox?.classList.add('hidden');
    }

    await loadDriversDirectory();
    await loadHomeOverviewKPIs();
}

async function loadHomeOverviewKPIs() {
    const setTxt = (id, v) => {
        const el = document.getElementById(id);
        if (el) el.textContent = String(v);
    };

    if (!isAuthenticated()) {
        setTxt('ovTotalBins', '--');
        setTxt('ovOverflowBins', 0);
        setTxt('ovTotalCollections', '--');
        setTxt('ovPendingCollections', 0);
        setTxt('ovTotalRoutes', '--');
        setTxt('ovTotalDrivers', '--');
        setTxt('ovAuthMode', 'Sign in required');
        return;
    }

    setTxt('ovAuthMode', isDriver() ? formatDriverIdentity(currentUser) : `${currentUser.username} (ADMIN)`);

    const collPath = isDriver() ? `/collections/driver/${currentUser.id}` : '/collections';
    const routePath = isDriver() ? `/routes/driver/${currentUser.id}` : '/routes';

    const [binsRes, collsRes, routesRes] = await Promise.all([
        apiRequest('bin', '/bins'),
        apiRequest('collection', collPath),
        apiRequest('route', routePath)
    ]);

    const bins = binsRes.ok && Array.isArray(binsRes.data)
        ? binsRes.data
        : (binsRes.networkError && demoFallbackEnabled ? SEEDED_BINS : []);
    const colls = collsRes.ok && Array.isArray(collsRes.data)
        ? collsRes.data
        : (collsRes.networkError && demoFallbackEnabled ? SEEDED_COLLECTIONS : []);
    const routes = routesRes.ok && Array.isArray(routesRes.data)
        ? routesRes.data
        : (routesRes.networkError && demoFallbackEnabled ? SEEDED_ROUTES : []);

    setTxt('ovTotalBins', bins.length);
    setTxt('ovOverflowBins', bins.filter(b => Number(b.fillLevel) >= 80.0).length);
    setTxt('ovTotalCollections', colls.length);
    setTxt('ovPendingCollections', colls.filter(c => c.status !== 'COMPLETED' && c.status !== 'CANCELLED').length);
    setTxt('ovTotalRoutes', routes.length);
    setTxt('ovTotalDrivers', driversState.length);
}

function switchAuthTab(tab) {
    const loginForm = document.getElementById('loginForm');
    const registerForm = document.getElementById('registerForm');
    const tabBtns = document.querySelectorAll('.auth-tabs .tab-btn');
    if (!loginForm || !registerForm || tabBtns.length < 2) return;

    const isLogin = tab === 'login';
    loginForm.classList.toggle('hidden', !isLogin);
    registerForm.classList.toggle('hidden', isLogin);
    tabBtns[0].classList.toggle('active', isLogin);
    tabBtns[1].classList.toggle('active', !isLogin);
}

function fillCreds(username, password) {
    document.getElementById('loginUsername').value = username;
    document.getElementById('loginPassword').value = password;
}

async function handleLogin(e) {
    e.preventDefault();
    const username = document.getElementById('loginUsername').value.trim();
    const password = document.getElementById('loginPassword').value;
    const res = await performLogin(username, password);
    if (res.ok) await initCurrentPage();
}

async function handleRegister(e) {
    e.preventDefault();
    const username = document.getElementById('regUsername').value.trim();
    const password = document.getElementById('regPassword').value;
    const email = (document.getElementById('regEmail')?.value || '').trim() || `${username}@ecoclean.org`;
    const role = document.getElementById('regRole').value;
    const fullName = (document.getElementById('regFullName').value || '').trim() || username;

    const res = await apiRequest('auth', '/auth/register', {
        method: 'POST',
        body: { username, password, email, role, fullName }
    });

    if (res.ok && res.data?.token) {
        authToken = res.data.token;
        currentUser = res.data;
        localStorage.setItem('ecoclean_token', authToken);
        localStorage.setItem('ecoclean_user', JSON.stringify(currentUser));
        showToast(`Registered ${res.data.username} (${res.data.role}).`);
        await initCurrentPage();
        return;
    }

    if (res.networkError && demoFallbackEnabled) {
        await performLogin(username, password);
        await initCurrentPage();
    } else if (!res.ok && res.status !== 403) {
        showToast(`Registration rejected (${res.status || 'OFFLINE'}): ${res.data?.message || 'Check input'}`, 'error');
    }
}

async function validateActiveToken() {
    if (!authToken) return;
    const res = await apiRequest('auth', `/auth/validate?token=${encodeURIComponent(authToken)}`, { auth: false });
    if (res.ok && res.data?.valid) {
        showToast(`JWT valid for ${res.data.username} (${res.data.role})`, 'info');
    } else {
        showToast(`JWT validation failed: ${res.data?.error || res.status}`, 'error');
    }
}

function copyToken() {
    if (!authToken) return;
    navigator.clipboard.writeText(`Bearer ${authToken}`);
    showToast('JWT Bearer Token copied to clipboard.', 'info');
}

function toggleAddDriverForm() {
    document.getElementById('quickAddDriverBox')?.classList.toggle('hidden');
}

async function submitQuickAddDriver() {
    const username = (document.getElementById('quickDriverUsername')?.value || '').trim();
    const fullName = (document.getElementById('quickDriverFullName')?.value || '').trim() || username;
    const email = (document.getElementById('quickDriverEmail')?.value || '').trim() || `${username}@ecoclean.org`;
    const password = document.getElementById('quickDriverPassword')?.value || 'driver123';

    if (!username) {
        showToast('Enter a driver username.', 'warn');
        return;
    }

    const res = await apiRequest('auth', '/auth/register', {
        method: 'POST',
        body: { username, password, email, role: 'DRIVER', fullName }
    });

    if (res.ok && res.data) {
        document.getElementById('quickDriverUsername').value = '';
        document.getElementById('quickDriverFullName').value = '';
        document.getElementById('quickDriverEmail').value = '';
        toggleAddDriverForm();
        await loadDriversDirectory();
        showToast(`Registered ${formatDriverIdentity(res.data)}.`);
    } else if (!res.ok && res.status !== 403) {
        showToast(`Driver registration failed (${res.status || 'OFFLINE'}): ${res.data?.message || 'Check inputs'}`, 'error');
    }
}

async function loadDriversDirectory() {
    const container = document.getElementById('driversContainer');
    if (!isAuthenticated()) {
        driversState = [];
        if (container) container.innerHTML = '<div class="api-log-empty">Sign in above to view live municipal drivers via <code>GET /auth/drivers</code>.</div>';
        return [];
    }

    const res = await apiRequest('auth', '/auth/drivers');
    if (res.ok && Array.isArray(res.data)) {
        driversState = res.data;
    } else if (res.networkError && demoFallbackEnabled) {
        driversState = [...SEEDED_DRIVERS];
    } else {
        driversState = [];
    }

    if (container) {
        container.innerHTML = driversState.length === 0
            ? '<div class="api-log-empty">No drivers loaded.</div>'
            : driversState.map(d => `
                <div class="driver-item">
                    <div class="driver-avatar"><i class="fa-solid fa-truck"></i></div>
                    <div class="driver-info">
                        <span class="driver-name">${escapeHtml(formatDriverIdentity(d))}</span>
                        <span class="driver-meta">@${escapeHtml(d.username)} &bull; ${escapeHtml(d.email || '')}</span>
                    </div>
                    <span class="badge badge-success">${escapeHtml(d.role || 'DRIVER')}</span>
                </div>
            `).join('');
    }
    return driversState;
}

// ==================== PAGE 2: BIN MONITORING SERVER (:8082) ====================
async function initBinsPage() {
    const gate = document.getElementById('binsAuthGate');
    const workspace = document.getElementById('binsWorkspace');
    if (!isAuthenticated()) {
        workspace?.classList.add('hidden');
        renderAuthGate('binsAuthGate', 'Bin Monitoring Server (:8082)');
        return;
    }
    if (gate) gate.innerHTML = '';
    workspace?.classList.remove('hidden');

    const targetBadge = document.getElementById('target-badge-bin');
    if (targetBadge) targetBadge.textContent = getTargetLabel('bin', '/bins');

    const banner = document.getElementById('binsRoleBanner');
    if (banner) {
        banner.className = `role-banner ${isAdmin() ? 'admin-scope' : 'driver-scope'}`;
        banner.innerHTML = isAdmin()
            ? '<div class="mode-banner-text"><i class="fa-solid fa-user-shield"></i><span><strong>ADMIN Access:</strong> Full Bin CRUD (View, Create Bin, Stream Telemetry, Empty Bin, Delete Bin).</span></div>'
            : `<div class="mode-banner-text"><i class="fa-solid fa-truck"></i><span><strong>${escapeHtml(formatDriverIdentity(currentUser))} Field Access:</strong> View Bins, Stream IoT Telemetry (&ge;80% triggers pickup), and Empty Bins. <em>Create &amp; Delete Bin require ADMIN.</em></span></div>`;
    }

    applyAdminVisibility(workspace);
    await loadBinsPageData(showingOverflowOnly);
}

async function loadBinsPageData(overflowOnly = showingOverflowOnly) {
    showingOverflowOnly = overflowOnly;
    const path = overflowOnly ? '/bins/overflowing' : '/bins';
    const res = await apiRequest('bin', path);

    if (res.ok && Array.isArray(res.data)) {
        binsState = res.data;
    } else if (res.networkError && demoFallbackEnabled) {
        binsState = overflowOnly ? SEEDED_BINS.filter(b => b.fillLevel >= 80) : [...SEEDED_BINS];
    } else {
        binsState = [];
    }
    renderBinsGrid(binsState);
}

function renderBinsGrid(bins) {
    const container = document.getElementById('binsContainer');
    if (!container) return;
    container.innerHTML = '';

    let normalCount = 0, alertCount = 0, fullCount = 0;
    const admin = isAdmin();

    if (!bins || bins.length === 0) {
        container.innerHTML = '<div class="api-log-empty" style="grid-column: 1 / -1;">No bins found.</div>';
    }

    (bins || []).forEach(bin => {
        const fill = Number(bin.fillLevel || 0);
        let statusClass = 'normal';
        if (fill >= 80.0) { statusClass = 'full'; fullCount++; }
        else if (fill >= 60.0) { statusClass = 'alert'; alertCount++; }
        else { normalCount++; }

        const coords = (bin.latitude != null && bin.longitude != null)
            ? `${Number(bin.latitude).toFixed(4)}, ${Number(bin.longitude).toFixed(4)}`
            : 'No GPS';

        const card = document.createElement('div');
        card.className = `bin-card ${statusClass}`;
        card.innerHTML = `
            <div class="bin-header">
                <span class="bin-id-tag">Bin #${escapeHtml(bin.binId)}</span>
                <span class="badge badge-${statusClass === 'full' ? 'danger' : statusClass === 'alert' ? 'warning' : 'success'}">
                    ${escapeHtml(bin.status || (fill >= 80 ? 'FULL' : fill >= 60 ? 'ALERT' : 'NORMAL'))}
                </span>
            </div>
            <div class="bin-location"><i class="fa-solid fa-location-dot"></i> ${escapeHtml(bin.location)}</div>
            <div class="gauge-bar-bg">
                <div class="gauge-bar-fill ${statusClass}" style="width: ${Math.min(100, Math.max(0, fill))}%;"></div>
            </div>
            <div class="bin-meta">
                <span>Fill: <strong>${fill.toFixed(1)}%</strong></span>
                <span>${escapeHtml(bin.capacityLiters || 240)}L &bull; ${escapeHtml(coords)}</span>
            </div>
            <div style="margin-top: 10px; display: flex; gap: 6px;">
                <button type="button" class="btn btn-sm btn-outline flex-1" onclick="emptyBinAction(${Number(bin.binId)})">
                    <i class="fa-solid fa-trash-can-arrow-up"></i> Empty
                </button>
                ${admin ? `<button type="button" class="btn btn-sm btn-outline" onclick="deleteBinAction(${Number(bin.binId)})" title="Delete Bin (ADMIN)"><i class="fa-solid fa-trash"></i></button>` : ''}
            </div>
        `;
        container.appendChild(card);
    });

    document.getElementById('statTotalBins').textContent = (bins || []).length;
    document.getElementById('statNormalBins').textContent = normalCount;
    document.getElementById('statAlertBins').textContent = alertCount;
    document.getElementById('statFullBins').textContent = fullCount;

    const telSelect = document.getElementById('telemetryBinSelect');
    if (telSelect) {
        const prev = telSelect.value;
        telSelect.innerHTML = bins.length === 0
            ? '<option value="">No bins</option>'
            : bins.map(b => `<option value="${b.binId}">Bin #${b.binId} - ${escapeHtml(b.location)} (${Number(b.fillLevel).toFixed(1)}%)</option>`).join('');
        if (prev && bins.some(b => String(b.binId) === String(prev))) telSelect.value = prev;
    }
}

function toggleAddBinForm() {
    document.getElementById('addBinForm')?.classList.toggle('hidden');
}

async function handleCreateBin(e) {
    e.preventDefault();
    const payload = {
        location: document.getElementById('newBinLocation').value.trim(),
        fillLevel: parseFloat(document.getElementById('newBinFill').value || '0'),
        capacityLiters: parseInt(document.getElementById('newBinCapacity').value || '240', 10),
        latitude: parseFloat(document.getElementById('newBinLat').value || '40.75'),
        longitude: parseFloat(document.getElementById('newBinLon').value || '-73.98')
    };

    const res = await apiRequest('bin', '/bins', { method: 'POST', body: payload });
    if (res.ok && res.data) {
        document.getElementById('addBinForm').reset();
        toggleAddBinForm();
        await loadBinsPageData(false);
        showToast(`Created Bin #${res.data.binId} (${res.data.location}).`);
    } else if (!res.ok && res.status !== 403 && res.status !== 503) {
        showToast(`Create bin failed (${res.status || 'OFFLINE'}): ${res.data?.message || 'Check inputs'}`, 'error');
    }
}

function updateFillSliderValue(val) {
    document.getElementById('fillLevelValue').textContent = `${parseFloat(val).toFixed(1)}%`;
}

function syncTelemetryBinValue() {
    const binId = parseInt(document.getElementById('telemetryBinSelect').value, 10);
    const targetBin = binsState.find(b => b.binId === binId);
    if (targetBin) {
        document.getElementById('fillLevelSlider').value = targetBin.fillLevel;
        updateFillSliderValue(targetBin.fillLevel);
    }
}

async function transmitTelemetry() {
    const binId = parseInt(document.getElementById('telemetryBinSelect').value, 10);
    if (!binId) { showToast('Select a bin first.', 'warn'); return; }

    const fillLevel = parseFloat(document.getElementById('fillLevelSlider').value);
    const batteryPercentage = parseFloat(document.getElementById('telemetryBattery')?.value || '94');
    const sensorNotes = (document.getElementById('telemetryNotes')?.value || 'IoT ultrasonic packet').trim();

    const res = await apiRequest('bin', `/bins/${binId}/telemetry`, {
        method: 'POST',
        body: { fillLevel, batteryPercentage, sensorNotes }
    });

    if (res.ok) {
        await loadBinsPageData(false);
        showToast(
            fillLevel >= 80.0
                ? `Bin #${binId} at ${fillLevel}% (FULL) — Automated pickup dispatched in Collection Server!`
                : `Telemetry updated Bin #${binId} to ${fillLevel}%.`,
            fillLevel >= 80.0 ? 'warn' : 'success'
        );
    }
}

async function emptyBinAction(binId) {
    const res = await apiRequest('bin', `/bins/${binId}/empty`, { method: 'PUT' });
    if (res.ok) {
        await loadBinsPageData(showingOverflowOnly);
        showToast(`Bin #${binId} emptied to 0.0%.`);
    }
}

async function deleteBinAction(binId) {
    const res = await apiRequest('bin', `/bins/${binId}`, { method: 'DELETE' });
    if (res.ok) {
        await loadBinsPageData(showingOverflowOnly);
        showToast(`Deleted Bin #${binId}.`, 'info');
    }
}

// ==================== PAGE 3: COLLECTION SERVER (:8083) ====================
async function initCollectionsPage() {
    const gate = document.getElementById('collectionsAuthGate');
    const workspace = document.getElementById('collectionsWorkspace');
    if (!isAuthenticated()) {
        workspace?.classList.add('hidden');
        renderAuthGate('collectionsAuthGate', 'Collection Server (:8083)');
        return;
    }
    if (gate) gate.innerHTML = '';
    workspace?.classList.remove('hidden');

    const admin = isAdmin();
    const banner = document.getElementById('collectionsRoleBanner');
    if (banner) {
        banner.className = `role-banner ${admin ? 'admin-scope' : 'driver-scope'}`;
        banner.innerHTML = admin
            ? '<div class="mode-banner-text"><i class="fa-solid fa-user-shield"></i><span><strong>ADMIN Fleet Dispatcher:</strong> View bin fill percentages, select &amp; assign <strong>multiple bins</strong> to a driver, and manage tasks.</span></div>'
            : `<div class="mode-banner-text"><i class="fa-solid fa-truck"></i><span><strong>${escapeHtml(formatDriverIdentity(currentUser))} Pickups:</strong> Viewing your assigned bins via <code>GET /collections/driver/${escapeHtml(currentUser.id)}</code>. Follow your active route on <a href="routes.html"><strong>Route Optimization</strong></a> or complete pickups here.</span></div>`;
    }

    applyAdminVisibility(workspace);
    const titleEl = document.getElementById('collectionsTableTitle');
    if (titleEl) {
        titleEl.innerHTML = admin
            ? '<i class="fa-solid fa-truck-pickup"></i> Fleet Collection Assignments'
            : `<i class="fa-solid fa-truck-pickup"></i> Assigned Bins for ${escapeHtml(formatDriverIdentity(currentUser))}`;
    }

    await refreshCollectionsWorkspace();
}

async function refreshCollectionsWorkspace() {
    const [binsRes, drvRes] = await Promise.all([
        apiRequest('bin', '/bins'),
        apiRequest('auth', '/auth/drivers')
    ]);
    binsState = binsRes.ok && Array.isArray(binsRes.data)
        ? binsRes.data
        : (binsRes.networkError && demoFallbackEnabled ? [...SEEDED_BINS] : []);
    driversState = drvRes.ok && Array.isArray(drvRes.data)
        ? drvRes.data
        : (drvRes.networkError && demoFallbackEnabled ? [...SEEDED_DRIVERS] : SEEDED_DRIVERS);

    populateCollectionDriverSelects();
    await loadCollectionsPageData();
    if (isAdmin()) {
        renderDispatchBinsChecklist();
    }
}

function populateCollectionDriverSelects() {
    const drvSel = document.getElementById('dispatchDriverSelect');
    if (drvSel) {
        const prev = drvSel.value;
        drvSel.innerHTML = driversState.map(d =>
            `<option value="${d.id}">${escapeHtml(formatDriverIdentity(d))}</option>`
        ).join('');
        if (prev && driversState.some(d => String(d.id) === String(prev))) drvSel.value = prev;
    }

    const drvFilter = document.getElementById('collectionDriverFilter');
    if (drvFilter) {
        const prev = drvFilter.value;
        drvFilter.innerHTML = '<option value="">All Drivers</option>' + driversState.map(d =>
            `<option value="${d.id}">${escapeHtml(formatDriverIdentity(d))}</option>`
        ).join('');
        if (prev) drvFilter.value = prev;
    }
}

async function loadCollectionsPageData() {
    let path = '/collections';
    if (isDriver()) {
        path = `/collections/driver/${currentUser.id}`;
    } else {
        const filterVal = document.getElementById('collectionDriverFilter')?.value;
        if (filterVal) path = `/collections/driver/${filterVal}`;
    }

    const res = await apiRequest('collection', path);
    if (res.ok && Array.isArray(res.data)) {
        collectionsState = res.data;
    } else if (res.networkError && demoFallbackEnabled) {
        collectionsState = isDriver()
            ? SEEDED_COLLECTIONS.filter(c => String(c.driverId) === String(currentUser.id))
            : [...SEEDED_COLLECTIONS];
    } else {
        collectionsState = [];
    }
    renderCollectionsTable();
}

function renderDispatchBinsChecklist() {
    const container = document.getElementById('dispatchBinsChecklist');
    if (!container) return;

    if (!binsState || binsState.length === 0) {
        container.innerHTML = '<div class="api-log-empty" style="grid-column: 1 / -1;">No bins loaded from Bin Monitoring (:8082).</div>';
        updateDispatchSelectionSummary();
        return;
    }

    const activeByBin = new Map();
    collectionsState.forEach(t => {
        if (t.status !== 'COMPLETED' && t.status !== 'CANCELLED' && t.driverId != null) {
            activeByBin.set(Number(t.binId), t);
        }
    });

    container.innerHTML = binsState.map(bin => {
        const id = Number(bin.binId);
        const fill = Number(bin.fillLevel || 0);
        const isSel = selectedDispatchBinIds.has(id);
        const statusClass = fill >= 80.0 ? 'full' : fill >= 60.0 ? 'alert' : 'normal';
        const badgeType = fill >= 80.0 ? 'danger' : fill >= 60.0 ? 'warning' : 'success';
        const activeTask = activeByBin.get(id);
        const assignedLabel = activeTask
            ? `Assigned: ${formatDriverIdentity(activeTask.driverId, driversState)}`
            : 'Available for dispatch';

        return `
            <label class="bin-select-card ${isSel ? 'selected' : ''}" for="chk-bin-${id}">
                <div class="bin-select-top">
                    <span class="bin-select-check">
                        <input type="checkbox" id="chk-bin-${id}" ${isSel ? 'checked' : ''} onchange="toggleDispatchBinSelection(${id}, this.checked)">
                        <span>Bin #${escapeHtml(id)}</span>
                    </span>
                    <span class="badge badge-${badgeType}">${fill.toFixed(1)}% ${escapeHtml(bin.status || statusClass.toUpperCase())}</span>
                </div>
                <div class="bin-select-loc"><i class="fa-solid fa-location-dot" style="color:var(--accent-sky);"></i> ${escapeHtml(bin.location)}</div>
                <div class="gauge-bar-bg" style="height:8px; margin-bottom:2px;">
                    <div class="gauge-bar-fill ${statusClass}" style="width: ${Math.min(100, Math.max(0, fill))}%;"></div>
                </div>
                <div class="bin-select-meta">
                    <span>Cap: ${escapeHtml(bin.capacityLiters || 240)}L</span>
                    <span>${escapeHtml(assignedLabel)}</span>
                </div>
            </label>
        `;
    }).join('');

    updateDispatchSelectionSummary();
}

function toggleDispatchBinSelection(binId, checked) {
    if (checked) selectedDispatchBinIds.add(Number(binId));
    else selectedDispatchBinIds.delete(Number(binId));
    renderDispatchBinsChecklist();
}

function selectDispatchBinsByThreshold(minFill) {
    selectedDispatchBinIds.clear();
    binsState.forEach(b => {
        if (Number(b.fillLevel || 0) >= minFill) {
            selectedDispatchBinIds.add(Number(b.binId));
        }
    });
    renderDispatchBinsChecklist();
}

function clearDispatchBinSelection() {
    selectedDispatchBinIds.clear();
    renderDispatchBinsChecklist();
}

function updateDispatchSelectionSummary() {
    const el = document.getElementById('dispatchSelectionSummary');
    if (!el) return;
    const driverId = document.getElementById('dispatchDriverSelect')?.value;
    const driverLabel = driverId ? formatDriverIdentity(driverId, driversState) : 'Selected Driver';
    const ids = Array.from(selectedDispatchBinIds).sort((a, b) => a - b);
    el.textContent = ids.length === 0
        ? `0 bins selected for ${driverLabel}`
        : `${ids.length} bin(s) selected [Bins: ${ids.map(x => '#' + x).join(', ')}] -> ${driverLabel}`;
}

async function dispatchMultipleBins() {
    const binIds = Array.from(selectedDispatchBinIds).sort((a, b) => a - b);
    const driverId = parseInt(document.getElementById('dispatchDriverSelect')?.value, 10);
    const notes = (document.getElementById('dispatchNotes')?.value || 'Assigned municipal pickup').trim();

    if (binIds.length === 0) {
        showToast('Select at least one bin to assign.', 'warn');
        return;
    }
    if (Number.isNaN(driverId)) {
        showToast('Select a target driver.', 'warn');
        return;
    }

    let successCount = 0;
    for (const binId of binIds) {
        const res = await apiRequest('collection', '/collections/schedule', {
            method: 'POST',
            body: { binId, driverId, notes }
        });
        if (res.ok) successCount++;
    }

    if (successCount > 0) {
        selectedDispatchBinIds.clear();
        await loadCollectionsPageData();
        renderDispatchBinsChecklist();
        showToast(`Assigned ${successCount} bin(s) to ${formatDriverIdentity(driverId, driversState)}. Go to Route Optimization to trigger the route!`);
    }
}

function renderCollectionsTable() {
    const tbody = document.getElementById('collectionsTbody');
    if (!tbody) return;
    tbody.innerHTML = '';
    const admin = isAdmin();

    if (!collectionsState || collectionsState.length === 0) {
        tbody.innerHTML = '<tr><td colspan="6" class="api-log-empty">No collection tasks assigned.</td></tr>';
        return;
    }

    collectionsState.forEach(c => {
        const binInfo = binsState.find(b => Number(b.binId) === Number(c.binId));
        const binLabel = binInfo
            ? `Bin #${c.binId} (${Number(binInfo.fillLevel).toFixed(1)}% · ${binInfo.location})`
            : `Bin #${c.binId}`;
        const driverLabel = formatDriverIdentity(c.driverId, driversState);
        const badgeType = c.status === 'COMPLETED' ? 'success' : c.status === 'CANCELLED' ? 'danger' : c.status === 'IN_PROGRESS' ? 'info' : 'warning';

        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td>#${escapeHtml(c.collectionId)}</td>
            <td>${escapeHtml(binLabel)}</td>
            <td><strong>${escapeHtml(driverLabel)}</strong></td>
            <td>${escapeHtml(c.notes || '')}</td>
            <td><span class="badge badge-${badgeType}">${escapeHtml(c.status)}</span></td>
            <td style="display:flex; gap:6px; align-items:center; flex-wrap:wrap;">
                ${c.status === 'REQUESTED' || c.status === 'DISPATCHED'
                    ? `<button type="button" class="btn btn-sm btn-accent" onclick="updateCollectionStatusAction(${Number(c.collectionId)}, 'IN_PROGRESS')">Start</button>`
                    : ''}
                ${c.status !== 'COMPLETED' && c.status !== 'CANCELLED'
                    ? `<button type="button" class="btn btn-sm btn-success" onclick="updateCollectionStatusAction(${Number(c.collectionId)}, 'COMPLETED')">Complete</button>`
                    : ''}
                ${admin ? `<button type="button" class="btn-icon" onclick="deleteCollectionAction(${Number(c.collectionId)})" title="Delete Task (ADMIN)"><i class="fa-solid fa-trash"></i></button>` : ''}
            </td>
        `;
        tbody.appendChild(tr);
    });
}

async function updateCollectionStatusAction(collectionId, status) {
    const res = await apiRequest('collection', `/collections/${collectionId}/status`, {
        method: 'PUT',
        body: { status }
    });
    if (res.ok) {
        await refreshCollectionsWorkspace();
        showToast(
            status === 'COMPLETED'
                ? `Task #${collectionId} COMPLETED — Bin Monitoring auto-emptied the bin!`
                : `Task #${collectionId} updated to ${status}.`
        );
    }
}

async function deleteCollectionAction(collectionId) {
    const res = await apiRequest('collection', `/collections/${collectionId}`, { method: 'DELETE' });
    if (res.ok) {
        await loadCollectionsPageData();
        if (isAdmin()) renderDispatchBinsChecklist();
        showToast(`Deleted task #${collectionId}.`, 'info');
    }
}

// ==================== PAGE 4: ROUTE OPTIMIZATION SERVER (:8084) ====================
async function initRoutesPage() {
    const gate = document.getElementById('routesAuthGate');
    const workspace = document.getElementById('routesWorkspace');
    if (!isAuthenticated()) {
        workspace?.classList.add('hidden');
        renderAuthGate('routesAuthGate', 'Route Optimization Server (:8084)');
        return;
    }
    if (gate) gate.innerHTML = '';
    workspace?.classList.remove('hidden');

    const admin = isAdmin();
    const banner = document.getElementById('routesRoleBanner');
    if (banner) {
        banner.className = `role-banner ${admin ? 'admin-scope' : 'driver-scope'}`;
        banner.innerHTML = admin
            ? '<div class="mode-banner-text"><i class="fa-solid fa-user-shield"></i><span><strong>ADMIN Route Planner:</strong> Review drivers allocated by Collection Server, generate Haversine TSP routes for their assigned bins, and trigger them as <code>ACTIVE</code> to the driver dashboard.</span></div>'
            : `<div class="mode-banner-text"><i class="fa-solid fa-truck"></i><span><strong>${escapeHtml(formatDriverIdentity(currentUser))} Active Route:</strong> Follow the optimized waypoint stops below to travel and collect your assigned bins.</span></div>`;
    }

    applyAdminVisibility(workspace);
    const titleEl = document.getElementById('routesListTitle');
    if (titleEl) {
        titleEl.innerHTML = admin
            ? '<i class="fa-solid fa-list-check"></i> Dispatched Fleet Routes'
            : `<i class="fa-solid fa-list-check"></i> Routes for ${escapeHtml(formatDriverIdentity(currentUser))}`;
    }

    await loadRoutesWorkspace();
}

async function loadRoutesWorkspace() {
    const collPath = isDriver() ? `/collections/driver/${currentUser.id}` : '/collections';
    const [binsRes, drvRes, collRes] = await Promise.all([
        apiRequest('bin', '/bins'),
        apiRequest('auth', '/auth/drivers'),
        apiRequest('collection', collPath)
    ]);

    binsState = binsRes.ok && Array.isArray(binsRes.data)
        ? binsRes.data
        : (binsRes.networkError && demoFallbackEnabled ? [...SEEDED_BINS] : []);
    driversState = drvRes.ok && Array.isArray(drvRes.data)
        ? drvRes.data
        : (drvRes.networkError && demoFallbackEnabled ? [...SEEDED_DRIVERS] : SEEDED_DRIVERS);
    collectionsState = collRes.ok && Array.isArray(collRes.data)
        ? collRes.data
        : (collRes.networkError && demoFallbackEnabled ? [...SEEDED_COLLECTIONS] : []);

    if (isAdmin()) {
        populateRouteAdminDropdowns();
        renderAllocatedDriversReview();
    }
    await loadRoutesPageData();
}

function populateRouteAdminDropdowns() {
    const drvSel = document.getElementById('routeDriverSelect');
    if (drvSel) {
        const prev = drvSel.value;
        drvSel.innerHTML = driversState.map(d =>
            `<option value="${d.id}">${escapeHtml(formatDriverIdentity(d))}</option>`
        ).join('');
        if (prev && driversState.some(d => String(d.id) === String(prev))) drvSel.value = prev;
    }

    const drvFilter = document.getElementById('routeDriverFilter');
    if (drvFilter) {
        const prev = drvFilter.value;
        drvFilter.innerHTML = '<option value="">All Drivers</option>' + driversState.map(d =>
            `<option value="${d.id}">${escapeHtml(formatDriverIdentity(d))}</option>`
        ).join('');
        if (prev) drvFilter.value = prev;
    }
}

function getAllocatedBinsByDriverMap() {
    const map = new Map();
    collectionsState.forEach(task => {
        if (task.driverId == null) return;
        if (task.status === 'COMPLETED' || task.status === 'CANCELLED') return;
        const dId = Number(task.driverId);
        if (!map.has(dId)) map.set(dId, []);
        map.get(dId).push(task);
    });
    return map;
}

function renderAllocatedDriversReview() {
    const container = document.getElementById('allocatedDriversContainer');
    if (!container) return;

    const allocMap = getAllocatedBinsByDriverMap();
    if (allocMap.size === 0) {
        container.innerHTML = '<div class="api-log-empty">No active driver bin allocations found in Collection Server yet. Assign bins to a driver in <a href="collections.html"><strong>Collection Server</strong></a>.</div>';
        return;
    }

    const cards = [];
    allocMap.forEach((tasks, driverId) => {
        const uniqueBinIds = [...new Set(tasks.map(t => Number(t.binId)))];
        const driverIdentity = formatDriverIdentity(driverId, driversState);

        const chipsHtml = uniqueBinIds.map(binId => {
            const b = binsState.find(x => Number(x.binId) === binId);
            const fill = b ? Number(b.fillLevel || 0) : null;
            const cls = fill != null && fill >= 80 ? 'chip-full' : fill != null && fill >= 60 ? 'chip-alert' : '';
            const label = b
                ? `Bin #${binId} (${fill.toFixed(1)}%) — ${b.location}`
                : `Bin #${binId}`;
            return `<span class="bin-chip ${cls}">${escapeHtml(label)}</span>`;
        }).join('');

        cards.push(`
            <div class="allocated-driver-card">
                <div class="allocated-driver-header">
                    <div class="allocated-driver-title">
                        <i class="fa-solid fa-truck" style="color:var(--accent-sky);"></i>
                        <span>${escapeHtml(driverIdentity)}</span>
                        <span class="badge badge-info">${uniqueBinIds.length} Assigned Bin(s)</span>
                    </div>
                    <div class="header-actions">
                        <button type="button" class="btn btn-sm btn-outline" onclick="selectDriverForSolver(${driverId})">
                            Select in Solver
                        </button>
                        <button type="button" class="btn btn-sm btn-purple" onclick="triggerRouteForAllocatedDriver(${driverId})">
                            <i class="fa-solid fa-bolt"></i> Generate &amp; Trigger Active Route
                        </button>
                    </div>
                </div>
                <div class="allocated-bin-chips">${chipsHtml}</div>
            </div>
        `);
    });

    container.innerHTML = cards.join('');
}

function selectDriverForSolver(driverId) {
    const sel = document.getElementById('routeDriverSelect');
    if (sel) sel.value = String(driverId);
    const scope = document.getElementById('routeBinScope');
    if (scope) scope.value = 'allocated';
    showToast(`Loaded ${formatDriverIdentity(driverId, driversState)} and their assigned bins into Solver.`, 'info');
}

function syncSolverBinsFromDriverAllocation() {
    // Kept for onchange hook when selecting target driver
}

async function triggerRouteForAllocatedDriver(driverId) {
    const allocMap = getAllocatedBinsByDriverMap();
    const tasks = allocMap.get(Number(driverId)) || [];
    const binIds = [...new Set(tasks.map(t => Number(t.binId)))];
    if (binIds.length === 0) {
        showToast(`No assigned bins found for ${formatDriverIdentity(driverId, driversState)}.`, 'warn');
        return;
    }
    await generateAndTriggerRoute(driverId, binIds);
}

async function loadRoutesPageData() {
    let path = '/routes';
    if (isDriver()) {
        path = `/routes/driver/${currentUser.id}`;
    } else {
        const filterVal = document.getElementById('routeDriverFilter')?.value;
        if (filterVal) path = `/routes/driver/${filterVal}`;
    }

    const res = await apiRequest('route', path);
    if (res.ok && Array.isArray(res.data)) {
        routesState = res.data;
    } else if (res.networkError && demoFallbackEnabled) {
        routesState = isDriver()
            ? SEEDED_ROUTES.filter(r => String(r.driverId) === String(currentUser.id))
            : [...SEEDED_ROUTES];
    } else {
        routesState = [];
    }

    renderRoutesList();
    if (routesState.length > 0) {
        const preferred = routesState.find(r => r.routeId === selectedRouteId)
            || routesState.slice().reverse().find(r => r.routeStatus === 'ACTIVE')
            || routesState[routesState.length - 1];
        renderRouteSolution(preferred);
    } else {
        clearRouteSolutionView();
    }
}

function clearRouteSolutionView() {
    const setTxt = (id, v) => { const el = document.getElementById(id); if (el) el.textContent = v; };
    setTxt('routeDriverLabel', isDriver() ? formatDriverIdentity(currentUser) : '--');
    setTxt('routeDist', '-- km');
    setTxt('routeTime', '-- mins');
    const badge = document.getElementById('routeStatusBadge');
    if (badge) { badge.textContent = 'NONE'; badge.className = 'badge badge-info'; }
    const timeline = document.getElementById('waypointsTimeline');
    if (timeline) timeline.innerHTML = '<div class="api-log-empty">No route assigned or triggered yet.</div>';
}

async function generateAndTriggerRoute(overrideDriverId = null, overrideBinIds = null) {
    const driverId = overrideDriverId != null
        ? Number(overrideDriverId)
        : (parseInt(document.getElementById('routeDriverSelect')?.value, 10) || 2);
    const scope = document.getElementById('routeBinScope')?.value || 'allocated';
    const startLatitude = parseFloat(document.getElementById('routeStartLat')?.value);
    const startLongitude = parseFloat(document.getElementById('routeStartLon')?.value);

    let binIds = Array.isArray(overrideBinIds) ? overrideBinIds : [];
    if (binIds.length === 0) {
        if (scope === 'allocated') {
            const tasks = getAllocatedBinsByDriverMap().get(driverId) || [];
            binIds = [...new Set(tasks.map(t => Number(t.binId)))];
            if (binIds.length === 0) {
                showToast(`${formatDriverIdentity(driverId, driversState)} has no pending bins in Collection Server. Assign bins first or switch Bin Source.`, 'warn');
                return;
            }
        } else if (scope === 'overflow') {
            binIds = binsState.filter(b => Number(b.fillLevel) >= 80.0).map(b => Number(b.binId));
        } else if (scope === 'all') {
            binIds = binsState.map(b => Number(b.binId));
        } else {
            binIds = binsState.filter(b => Number(b.fillLevel) >= 60.0).map(b => Number(b.binId));
        }
    }
    if (binIds.length === 0) binIds = [2, 4];

    const genRes = await apiRequest('route', '/routes/generate', {
        method: 'POST',
        body: {
            driverId,
            binIds,
            ...(Number.isFinite(startLatitude) ? { startLatitude } : {}),
            ...(Number.isFinite(startLongitude) ? { startLongitude } : {})
        }
    });

    if (genRes.ok && genRes.data) {
        let finalRoute = genRes.data;
        // Immediately trigger as ACTIVE so it displays on the driver's active route dashboard
        const actRes = await apiRequest('route', `/routes/${finalRoute.routeId}/status`, {
            method: 'PUT',
            body: { status: 'ACTIVE' }
        });
        if (actRes.ok && actRes.data) finalRoute = actRes.data;

        selectedRouteId = finalRoute.routeId;
        await loadRoutesPageData();
        renderRouteSolution(finalRoute);
        showToast(`Triggered ACTIVE Route #${finalRoute.routeId} for ${formatDriverIdentity(driverId, driversState)} (${finalRoute.totalDistanceKm} km).`);
    }
}

function renderRouteSolution(route) {
    if (!route) return;
    selectedRouteId = route.routeId;

    const driverLabel = formatDriverIdentity(route.driverId, driversState);
    const drvEl = document.getElementById('routeDriverLabel');
    if (drvEl) drvEl.textContent = driverLabel;
    document.getElementById('routeDist').textContent = `${Number(route.totalDistanceKm ?? 0).toFixed(2)} km`;
    document.getElementById('routeTime').textContent = `${route.estimatedTimeMinutes ?? 0} mins`;

    const badge = document.getElementById('routeStatusBadge');
    badge.textContent = route.routeStatus || 'PLANNED';
    badge.className = `badge badge-${route.routeStatus === 'COMPLETED' || route.routeStatus === 'ACTIVE' ? 'success' : 'info'}`;

    const timeline = document.getElementById('waypointsTimeline');
    timeline.innerHTML = '';

    const waypoints = Array.isArray(route.waypoints) && route.waypoints.length > 0
        ? route.waypoints
        : (route.assignedBins || []).map((id, idx) => ({ step: idx + 1, binId: id, location: `Municipal Bin #${id}`, fillLevel: null }));

    if (waypoints.length === 0) {
        timeline.innerHTML = '<div class="api-log-empty">No waypoints available.</div>';
        return;
    }

    waypoints.forEach((wp, idx) => {
        const liveBin = binsState.find(b => Number(b.binId) === Number(wp.binId));
        const fillVal = liveBin ? Number(liveBin.fillLevel) : (wp.fillLevel != null ? Number(wp.fillLevel) : null);
        const fillText = fillVal != null ? `${fillVal.toFixed(1)}%` : 'N/A';

        // Find matching collection task for this route's driver & bin
        const matchingTasks = collectionsState.filter(t =>
            Number(t.binId) === Number(wp.binId) &&
            (t.driverId == null || Number(t.driverId) === Number(route.driverId))
        );
        const pendingTask = matchingTasks.find(t => t.status !== 'COMPLETED' && t.status !== 'CANCELLED');
        const allDone = !pendingTask && matchingTasks.some(t => t.status === 'COMPLETED');

        const step = document.createElement('div');
        step.className = `timeline-step-rich ${allDone || (fillVal === 0 && !pendingTask) ? 'step-done' : ''}`;

        let actionHtml = '';
        if (pendingTask) {
            actionHtml = `
                <span class="badge badge-${pendingTask.status === 'IN_PROGRESS' ? 'info' : 'warning'}">${escapeHtml(pendingTask.status)}</span>
                ${pendingTask.status !== 'IN_PROGRESS'
                    ? `<button type="button" class="btn btn-sm btn-accent" onclick="driverTravelStartStop(${Number(pendingTask.collectionId)})">Travel</button>`
                    : ''}
                <button type="button" class="btn btn-sm btn-success" onclick="driverCollectRouteBin(${Number(pendingTask.collectionId)}, ${Number(wp.binId)}, ${Number(route.routeId)})">
                    <i class="fa-solid fa-check"></i> Collect Bin
                </button>
            `;
        } else if (allDone) {
            actionHtml = '<span class="badge badge-success">COLLECTED (0%)</span>';
        } else {
            actionHtml = `<button type="button" class="btn btn-sm btn-outline" onclick="driverEmptyDirectFromRoute(${Number(wp.binId)}, ${Number(route.routeId)})">Empty Bin</button>`;
        }

        step.innerHTML = `
            <div class="timeline-step-left">
                <div class="step-num">${escapeHtml(wp.step || idx + 1)}</div>
                <div class="step-info">
                    <div class="step-loc">${escapeHtml(liveBin?.location || wp.location || `Bin #${wp.binId}`)} (Bin #${escapeHtml(wp.binId)})</div>
                    <div style="font-size: 0.72rem; color: var(--text-muted);">Current Fill Level: <strong>${escapeHtml(fillText)}</strong></div>
                </div>
            </div>
            <div class="timeline-step-actions">${actionHtml}</div>
        `;
        timeline.appendChild(step);
    });

    if (route.routeStatus === 'ACTIVE') {
        const footer = document.createElement('div');
        footer.style.cssText = 'display:flex; justify-content:flex-end; margin-top:6px;';
        footer.innerHTML = `
            <button type="button" class="btn btn-sm btn-success" onclick="updateRouteStatusAction(${Number(route.routeId)}, 'COMPLETED')">
                <i class="fa-solid fa-flag-checkered"></i> Finish &amp; Complete Route #${escapeHtml(route.routeId)}
            </button>
        `;
        timeline.appendChild(footer);
    }
}

async function driverTravelStartStop(collectionId) {
    const res = await apiRequest('collection', `/collections/${collectionId}/status`, {
        method: 'PUT',
        body: { status: 'IN_PROGRESS' }
    });
    if (res.ok) {
        await loadRoutesWorkspace();
        showToast(`Driver en route for Collection #${collectionId} (IN_PROGRESS).`, 'info');
    }
}

async function driverCollectRouteBin(collectionId, binId, routeId) {
    const res = await apiRequest('collection', `/collections/${collectionId}/status`, {
        method: 'PUT',
        body: { status: 'COMPLETED' }
    });
    if (res.ok) {
        selectedRouteId = routeId;
        await loadRoutesWorkspace();
        showToast(`Bin #${binId} collected & emptied to 0.0%!`);
    }
}

async function driverEmptyDirectFromRoute(binId, routeId) {
    const res = await apiRequest('bin', `/bins/${binId}/empty`, { method: 'PUT' });
    if (res.ok) {
        selectedRouteId = routeId;
        await loadRoutesWorkspace();
        showToast(`Bin #${binId} emptied to 0.0%.`);
    }
}

function renderRoutesList() {
    const container = document.getElementById('routesListContainer');
    if (!container) return;
    const admin = isAdmin();

    if (!routesState || routesState.length === 0) {
        container.innerHTML = '<div class="api-log-empty">No routes assigned yet.</div>';
        return;
    }

    container.innerHTML = routesState.slice().reverse().map(route => {
        const isSel = route.routeId === selectedRouteId ? 'active-route' : '';
        const binsLabel = Array.isArray(route.assignedBins) ? route.assignedBins.join(' -> ') : '';
        const driverIdentity = formatDriverIdentity(route.driverId, driversState);
        return `
            <div class="route-item ${isSel}" onclick="selectSavedRoute(${Number(route.routeId)})">
                <div>
                    <div class="route-item-meta">Route #${escapeHtml(route.routeId)} &bull; ${escapeHtml(driverIdentity)} &bull; <strong>${escapeHtml(route.routeStatus)}</strong></div>
                    <div class="route-item-sub">${escapeHtml(route.totalDistanceKm)} km &bull; ${escapeHtml(route.estimatedTimeMinutes)} mins &bull; Stops [${escapeHtml(binsLabel)}]</div>
                </div>
                <div class="route-item-actions" onclick="event.stopPropagation()">
                    ${route.routeStatus === 'PLANNED' ? `<button type="button" class="btn btn-sm btn-outline" onclick="updateRouteStatusAction(${Number(route.routeId)}, 'ACTIVE')">Trigger</button>` : ''}
                    ${route.routeStatus === 'ACTIVE' ? `<button type="button" class="btn btn-sm btn-success" onclick="updateRouteStatusAction(${Number(route.routeId)}, 'COMPLETED')">Complete</button>` : ''}
                    ${admin ? `<button type="button" class="btn-icon" onclick="deleteRouteAction(${Number(route.routeId)})" title="Delete Route (ADMIN)"><i class="fa-solid fa-trash"></i></button>` : ''}
                </div>
            </div>
        `;
    }).join('');
}

function selectSavedRoute(routeId) {
    const found = routesState.find(r => r.routeId === routeId);
    if (found) {
        renderRouteSolution(found);
        renderRoutesList();
    }
}

async function updateRouteStatusAction(routeId, status) {
    const res = await apiRequest('route', `/routes/${routeId}/status`, {
        method: 'PUT',
        body: { status }
    });
    if (res.ok && res.data) {
        selectedRouteId = routeId;
        await loadRoutesWorkspace();
        showToast(`Route #${routeId} updated to ${status}.`);
    }
}

async function deleteRouteAction(routeId) {
    const res = await apiRequest('route', `/routes/${routeId}`, { method: 'DELETE' });
    if (res.ok) {
        await loadRoutesWorkspace();
        showToast(`Deleted Route #${routeId}.`, 'info');
    }
}

// ==================== PAGE 5: EUREKA & API GATEWAY (:8761 / :8080) ====================
function setDiagBadge(id, type, label) {
    const el = document.getElementById(id);
    if (!el) return;
    el.className = `badge badge-${type}`;
    el.textContent = label;
}

async function loadGatewayPageData() {
    renderApiLog();

    setDiagBadge('diagGatewayHealth', gatewayReachable ? 'success' : gatewayCorsBlocked ? 'warning' : 'danger',
        gatewayReachable ? 'UP :8080' : gatewayCorsBlocked ? 'RESTART FOR CORS' : 'OFFLINE');
    setDiagBadge('diagEurekaHealth', (gatewayReachable || gatewayCorsBlocked) ? 'success' : 'danger',
        (gatewayReachable || gatewayCorsBlocked) ? 'ACTIVE :8761' : 'UNKNOWN');
    setDiagBadge('diagAuthHealth', directAuthReachable ? 'success' : 'danger',
        directAuthReachable ? 'UP :8081' : 'OFFLINE');

    if (!isAuthenticated()) {
        setDiagBadge('diagBinHealth', 'warning', 'SIGN IN REQ');
        setDiagBadge('diagCollectionHealth', 'warning', 'SIGN IN REQ');
        setDiagBadge('diagRouteHealth', 'warning', 'SIGN IN REQ');
        return;
    }

    const [b, c, r] = await Promise.all([
        apiRequest('bin', '/bins'),
        apiRequest('collection', isDriver() ? `/collections/driver/${currentUser.id}` : '/collections'),
        apiRequest('route', isDriver() ? `/routes/driver/${currentUser.id}` : '/routes')
    ]);

    setDiagBadge('diagBinHealth', b.ok ? 'success' : b.status === 503 ? 'danger' : 'warning',
        b.ok ? 'UP :8082' : b.status ? `HTTP ${b.status}` : 'OFFLINE');
    setDiagBadge('diagCollectionHealth', c.ok ? 'success' : c.status === 503 ? 'danger' : 'warning',
        c.ok ? 'UP :8083' : c.status ? `HTTP ${c.status}` : 'OFFLINE');
    setDiagBadge('diagRouteHealth', r.ok ? 'success' : r.status === 503 ? 'danger' : 'warning',
        r.ok ? 'UP :8084' : r.status ? `HTTP ${r.status}` : 'OFFLINE');
}

async function runSecurityProbe(kind) {
    const out = document.getElementById('rbacProbeResult');
    let res;
    if (kind === 'unauth-bins') {
        res = await apiRequest('bin', '/bins', { auth: false, skipAuthToast: true });
    } else if (kind === 'driver-route') {
        res = await apiRequest('route', '/routes/generate', {
            method: 'POST',
            skipForbiddenToast: true,
            body: { driverId: 2, binIds: [2, 4] }
        });
    } else {
        res = await apiRequest('bin', '/bins/999', { skipAuthToast: true });
    }
    if (out) {
        out.textContent = JSON.stringify({
            httpStatus: res.status || 'OFFLINE',
            roleUsed: kind === 'unauth-bins' ? 'NONE (Unauthenticated)' : (getUserRole() || 'NONE'),
            body: res.data
        }, null, 2);
    }
}
