const isLocalDevOrigin = window.location.protocol === 'file:'
    || (['localhost', '127.0.0.1'].includes(window.location.hostname) && !['', '80', '443'].includes(window.location.port));
const DEFAULT_GATEWAY_URL = isLocalDevOrigin ? 'http://localhost:8080' : window.location.origin;
const DIRECT_SERVICE_URLS = {
    auth: 'http://localhost:8081',
    bin: 'http://localhost:8082',
    collection: 'http://localhost:8083',
    route: 'http://localhost:8084'
};

let gatewayUrl = (localStorage.getItem('ecoclean_gateway_url') || DEFAULT_GATEWAY_URL).replace(/\/+$/, '');
let routingMode = localStorage.getItem('ecoclean_routing_mode') || 'gateway';
let authToken = localStorage.getItem('ecoclean_token') || '';
let currentUser = JSON.parse(localStorage.getItem('ecoclean_user') || 'null');
let demoFallbackEnabled = localStorage.getItem('ecoclean_demo_fallback') === 'true';

let gatewayReachable = false;
let gatewayCorsBlocked = false;
let directAuthReachable = false;
let apiLogs = JSON.parse(sessionStorage.getItem('ecoclean_api_logs') || '[]');

const SEEDED_BINS = [
    { binId: 1, location: 'Central Park Plaza - Gate A', fillLevel: 35.0, status: 'NORMAL', capacityLiters: 240, latitude: 40.785091, longitude: -73.968285 },
    { binId: 2, location: 'Downtown Metro Terminal', fillLevel: 85.5, status: 'FULL', capacityLiters: 360, latitude: 40.758896, longitude: -73.985130 },
    { binId: 3, location: 'Tech District - Innovation Way', fillLevel: 62.0, status: 'ALERT', capacityLiters: 240, latitude: 40.750504, longitude: -73.993439 },
    { binId: 4, location: 'Harbor Bay Promenade', fillLevel: 91.0, status: 'FULL', capacityLiters: 360, latitude: 40.706086, longitude: -74.008851 },
    { binId: 5, location: 'University Campus Square', fillLevel: 15.0, status: 'NORMAL', capacityLiters: 180, latitude: 40.729100, longitude: -73.996500 }
];

const SEEDED_COLLECTIONS = [
    { collectionId: 1, binId: 2, driverId: 2, status: 'DISPATCHED', notes: 'High urgency collection at metro terminal' },
    { collectionId: 2, binId: 4, driverId: 3, status: 'REQUESTED', notes: 'Promenade overflow warning' }
];

const SEEDED_DRIVERS = [
    { id: 2, username: 'driver1', fullName: 'John EcoDriver', email: 'driver1@ecoclean.org', role: 'DRIVER' },
    { id: 3, username: 'driver2', fullName: 'Sarah CleanRoute', email: 'driver2@ecoclean.org', role: 'DRIVER' }
];

const SEEDED_ROUTES = [
    {
        routeId: 1,
        driverId: 2,
        assignedBins: [2, 4],
        routeStatus: 'ACTIVE',
        totalDistanceKm: 6.4,
        estimatedTimeMinutes: 18,
        waypoints: [
            { step: 1, binId: 2, location: 'Downtown Metro Terminal', fillLevel: 85.5 },
            { step: 2, binId: 4, location: 'Harbor Bay Promenade', fillLevel: 91.0 }
        ]
    }
];

function escapeHtml(str) {
    return String(str ?? '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function getUserRole() {
    return currentUser?.role ? String(currentUser.role).trim().toUpperCase() : '';
}

function isAuthenticated() {
    return Boolean(authToken && currentUser);
}

function isAdmin() {
    return isAuthenticated() && getUserRole() === 'ADMIN';
}

function isDriver() {
    return isAuthenticated() && getUserRole() === 'DRIVER';
}

function formatDriverIdentity(driverOrId, driversList = []) {
    if (driverOrId && typeof driverOrId === 'object') {
        const id = driverOrId.id ?? '?';
        const name = driverOrId.fullName || driverOrId.username || `Driver ${id}`;
        return `Driver*${id} (${name})`;
    }
    if (driverOrId == null || driverOrId === '') {
        return 'Unassigned';
    }
    const found = (driversList || []).find(d => String(d.id) === String(driverOrId));
    if (found) {
        return `Driver*${found.id} (${found.fullName || found.username})`;
    }
    return `Driver*${driverOrId}`;
}

function getBaseUrl(serviceKey) {
    if (routingMode === 'direct' && DIRECT_SERVICE_URLS[serviceKey]) {
        return DIRECT_SERVICE_URLS[serviceKey];
    }
    return gatewayUrl;
}

function getTargetLabel(serviceKey, gwPath) {
    if (routingMode === 'direct' && DIRECT_SERVICE_URLS[serviceKey]) {
        return `${DIRECT_SERVICE_URLS[serviceKey].replace(/^https?:\/\//, '')}${gwPath}`;
    }
    return `${gatewayUrl.replace(/^https?:\/\//, '')}${gwPath}`;
}

function showToast(message, type = 'success') {
    let container = document.getElementById('toastContainer');
    if (!container) {
        container = document.createElement('div');
        container.id = 'toastContainer';
        container.className = 'toast-container';
        document.body.appendChild(container);
    }
    const toast = document.createElement('div');
    const suffix = type === 'error' ? 'toast-error' : type === 'warn' ? 'toast-warn' : type === 'info' ? 'toast-info' : '';
    toast.className = `toast ${suffix}`;
    toast.innerHTML = `
        <span>${escapeHtml(message)}</span>
        <button type="button" class="btn-icon" aria-label="Dismiss" onclick="this.parentElement.remove()">
            <i class="fa-solid fa-xmark"></i>
        </button>
    `;
    container.appendChild(toast);
    setTimeout(() => toast.remove(), 5000);
}

function logApiCall(method, url, status, detail = '') {
    apiLogs.unshift({ method, url, status, detail, role: getUserRole() || 'ANON' });
    if (apiLogs.length > 20) apiLogs.pop();
    sessionStorage.setItem('ecoclean_api_logs', JSON.stringify(apiLogs));
    renderApiLog();
}

function clearApiLog() {
    apiLogs = [];
    sessionStorage.setItem('ecoclean_api_logs', '[]');
    renderApiLog();
}

function renderApiLog() {
    const html = apiLogs.length === 0
        ? '<div class="api-log-empty">No API requests recorded in this session yet.</div>'
        : apiLogs.map(item => {
            const num = Number(item.status);
            const cls = item.status === 'OFFLINE' || num >= 500 ? 'status-err' : num >= 400 ? 'status-warn' : '';
            return `
                <div class="api-log-item ${cls}">
                    <span class="api-method">${escapeHtml(item.method)}</span>
                    <span class="api-endpoint" title="${escapeHtml(item.detail)}">[${escapeHtml(item.role)}] ${escapeHtml(item.url)}${item.detail ? ' — ' + escapeHtml(item.detail) : ''}</span>
                    <span class="api-status-pill">${escapeHtml(String(item.status))}</span>
                </div>
            `;
        }).join('');

    ['apiLogContainer', 'overviewApiLogContainer'].forEach(id => {
        const el = document.getElementById(id);
        if (el) el.innerHTML = html;
    });
}

async function apiRequest(serviceKey, path, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const baseUrl = serviceKey === 'gateway' ? gatewayUrl : getBaseUrl(serviceKey);
    const fullUrl = `${baseUrl}${path}`;
    const includeAuth = options.auth !== false && authToken;
    const headers = {
        ...(options.body !== undefined ? { 'Content-Type': 'application/json' } : {}),
        ...(includeAuth ? { 'Authorization': `Bearer ${authToken}` } : {}),
        ...(options.headers || {})
    };

    try {
        const response = await fetch(fullUrl, {
            method,
            headers,
            body: options.body !== undefined ? JSON.stringify(options.body) : undefined
        });

        if (serviceKey === 'gateway') gatewayReachable = true;
        const text = await response.text();
        let data = null;
        if (text) {
            try { data = JSON.parse(text); } catch { data = { message: text }; }
        }

        const msg = data?.message || data?.error || (data?.status ? `status=${data.status}` : '');
        logApiCall(method, fullUrl.replace(/^https?:\/\//, ''), response.status, msg);

        if (response.status === 401 && includeAuth && !options.skipAuthToast) {
            showToast(`401 Unauthorized on ${path}: ${msg || 'Token invalid/expired. Sign in again.'}`, 'warn');
        } else if (response.status === 403 && !options.skipForbiddenToast) {
            showToast(`403 Forbidden: ${msg || 'Your role cannot perform this action.'}`, 'error');
        } else if (response.status === 503) {
            showToast(`503 Service Unavailable: ${msg || 'Microservice unavailable in Eureka.'}`, 'error');
        }

        return { ok: response.ok, status: response.status, data, networkError: false };
    } catch (err) {
        if (serviceKey === 'gateway') gatewayReachable = false;
        logApiCall(method, fullUrl.replace(/^https?:\/\//, ''), 'OFFLINE', 'Connection/CORS error');
        return { ok: false, status: 0, data: null, networkError: true, error: err };
    }
}

async function probeOpaqueReachable(url) {
    try {
        await fetch(url, { mode: 'no-cors' });
        return true;
    } catch {
        return false;
    }
}

async function checkGatewayAndAuthHealth() {
    gatewayCorsBlocked = false;
    directAuthReachable = false;

    const gwHealth = await apiRequest('gateway', '/actuator/health', { auth: false });
    if (gwHealth.ok && gwHealth.data?.status === 'UP') {
        gatewayReachable = true;
    } else if (!gwHealth.networkError) {
        gatewayReachable = true;
    } else {
        gatewayReachable = false;
        gatewayCorsBlocked = await probeOpaqueReachable(`${gatewayUrl}/actuator/health`);
    }

    if (authToken) {
        const val = await apiRequest('auth', `/auth/validate?token=${encodeURIComponent(authToken)}`, { auth: false });
        if (val.ok && val.data?.valid) {
            directAuthReachable = true;
        } else if (!val.networkError && val.status === 400) {
            directAuthReachable = true;
        }
    } else if (routingMode === 'direct') {
        directAuthReachable = await probeOpaqueReachable(`${DIRECT_SERVICE_URLS.auth}/auth/login`);
    } else {
        directAuthReachable = gatewayReachable;
    }

    updateShellStatusUI();
}

function renderShell(activePage, title, subtitle) {
    const navItems = [
        { id: 'home', href: 'index.html', icon: 'fa-key', label: 'Portal & Auth', port: ':8081' },
        { id: 'bins', href: 'bins.html', icon: 'fa-dumpster', label: 'Bin Monitoring', port: ':8082' },
        { id: 'collections', href: 'collections.html', icon: 'fa-truck-pickup', label: 'Collection Server', port: ':8083' },
        { id: 'routes', href: 'routes.html', icon: 'fa-route', label: 'Route Optimization', port: ':8084' },
        { id: 'gateway', href: 'gateway.html', icon: 'fa-diagram-project', label: 'Eureka & Gateway', port: ':8080' }
    ];

    const role = getUserRole();
    const roleBadge = role === 'ADMIN'
        ? '<span class="badge badge-success">ADMIN</span>'
        : role === 'DRIVER'
            ? '<span class="badge badge-info">DRIVER</span>'
            : '<span class="badge badge-lock">GUEST</span>';

    const sidebarEl = document.getElementById('appSidebar');
    if (sidebarEl) {
        sidebarEl.innerHTML = `
            <a href="index.html" class="brand">
                <div class="brand-icon"><i class="fa-solid fa-recycle"></i></div>
                <div class="brand-text">
                    <h1>EcoClean <span>Platform</span></h1>
                    <p>Smart Waste Microservices</p>
                </div>
            </a>

            <div>
                <div class="nav-section-label">Server Pages</div>
                <nav class="sidebar-nav">
                    ${navItems.map(item => `
                        <a href="${item.href}" class="nav-link ${item.id === activePage ? 'active' : ''}">
                            <span class="nav-link-left">
                                <i class="fa-solid ${item.icon}"></i>
                                <span>${escapeHtml(item.label)}</span>
                            </span>
                            <span class="nav-port">${escapeHtml(item.port)}</span>
                        </a>
                    `).join('')}
                </nav>
            </div>

            <div class="sidebar-session-card">
                <div class="session-user-row">
                    <span class="session-name" id="sidebarUserName">${isAuthenticated() ? escapeHtml(currentUser.username) : 'Not Signed In'}</span>
                    ${roleBadge}
                </div>
                <div class="session-sub" id="sidebarUserSub">${isAuthenticated()
                ? (isDriver()
                    ? escapeHtml(formatDriverIdentity(currentUser))
                    : `${escapeHtml(currentUser.fullName || currentUser.username)} &bull; ID #${escapeHtml(currentUser.id)}`)
                : 'Sign in on Portal to access protected servers'
            }</div>
                <div style="display:flex; gap:6px; margin-top:4px;">
                    ${isAuthenticated()
                ? `<button type="button" class="btn btn-sm btn-outline flex-1" onclick="logoutAndRefresh()"><i class="fa-solid fa-right-from-bracket"></i> Sign Out</button>`
                : `<a href="index.html" class="btn btn-sm btn-primary flex-1"><i class="fa-solid fa-right-to-bracket"></i> Sign In</a>`}
                </div>
            </div>
        `;
    }

    const topbarEl = document.getElementById('appTopbar');
    if (topbarEl) {
        topbarEl.innerHTML = `
            <div class="page-title-block">
                <h2>${title}</h2>
                <p>${subtitle}</p>
            </div>
            <div class="topbar-controls">
                <label class="gateway-url-pill" title="API Gateway Base URL">
                    <i class="fa-solid fa-plug"></i>
                    <input type="text" id="gatewayUrlInput" value="${escapeHtml(gatewayUrl)}" aria-label="API Gateway URL">
                    <button type="button" class="btn-chip" onclick="applyGatewayUrl()">Connect</button>
                </label>
                <select id="routingModeSelect" class="routing-select" onchange="setRoutingMode(this.value)">
                    <option value="gateway" ${routingMode === 'gateway' ? 'selected' : ''}>Via API Gateway (:8080)</option>
                    <option value="direct" ${routingMode === 'direct' ? 'selected' : ''}>Direct Server Ports (:8081-:8084)</option>
                </select>
                <button type="button" class="btn btn-sm btn-outline" onclick="window.onPageRefresh ? window.onPageRefresh() : location.reload()">
                    <i class="fa-solid fa-rotate"></i> Sync
                </button>
                <div class="topology-badge offline" id="gatewayConnectionBadge">
                    <span class="pulse-dot" id="gatewayPulseDot"></span>
                    <span id="gatewayStatusText">Checking...</span>
                </div>
            </div>
        `;
    }

    const demoToggle = document.getElementById('demoFallbackToggle');
    if (demoToggle) demoToggle.checked = demoFallbackEnabled;
}

function updateShellStatusUI() {
    const badge = document.getElementById('gatewayConnectionBadge');
    const dot = document.getElementById('gatewayPulseDot');
    const statusText = document.getElementById('gatewayStatusText');
    const banner = document.getElementById('modeBanner');
    const bannerMsg = document.getElementById('modeBannerMessage');
    const quickLoginBtn = document.getElementById('quickBannerLoginBtn');

    if (badge && dot && statusText) {
        badge.classList.remove('offline', 'down', 'direct-mode');
        dot.classList.remove('offline', 'down', 'direct-mode');
        if (routingMode === 'direct' && (directAuthReachable || isAuthenticated())) {
            badge.classList.add('direct-mode');
            dot.classList.add('direct-mode');
            statusText.textContent = 'Direct Ports (:8081-:8084)';
        } else if (gatewayReachable) {
            statusText.textContent = `Live Gateway (${gatewayUrl.replace(/^https?:\/\//, '')})`;
        } else if (gatewayCorsBlocked) {
            badge.classList.add('offline');
            dot.classList.add('offline');
            statusText.textContent = 'Gateway CORS Restart Needed';
        } else if (demoFallbackEnabled) {
            badge.classList.add('offline');
            dot.classList.add('offline');
            statusText.textContent = 'Offline (Demo Fallback)';
        } else {
            badge.classList.add('down');
            dot.classList.add('down');
            statusText.textContent = 'Backend Offline';
        }
    }

    if (banner && bannerMsg) {
        if (quickLoginBtn) quickLoginBtn.classList.add('hidden');
        if (gatewayCorsBlocked && routingMode === 'gateway') {
            banner.classList.remove('hidden', 'info');
            bannerMsg.textContent = `API Gateway (${gatewayUrl}) is running without the updated CORS headers. Restart api-gateway (:8080) or switch to Direct Server Ports (:8081-:8084).`;
        } else if (!gatewayReachable && routingMode === 'gateway') {
            banner.classList.remove('hidden', 'info');
            bannerMsg.textContent = demoFallbackEnabled
                ? `Gateway ${gatewayUrl} unreachable. Demo Fallback mode active.`
                : `Gateway ${gatewayUrl} unreachable. Start services, use Direct Server Ports, or enable Demo Fallback.`;
        } else if (!isAuthenticated()) {
            banner.classList.remove('hidden');
            banner.classList.add('info');
            bannerMsg.textContent = 'Backend connected. Sign in as ADMIN or DRIVER to access protected microservice endpoints.';
            if (quickLoginBtn) quickLoginBtn.classList.remove('hidden');
        } else {
            banner.classList.add('hidden');
        }
    }
}

function applyGatewayUrl() {
    const val = (document.getElementById('gatewayUrlInput')?.value || '').trim().replace(/\/+$/, '');
    if (!val) return;
    gatewayUrl = val;
    localStorage.setItem('ecoclean_gateway_url', gatewayUrl);
    showToast(`Gateway URL set to ${gatewayUrl}`, 'info');
    if (window.onPageRefresh) window.onPageRefresh();
}

function setRoutingMode(mode) {
    routingMode = mode === 'direct' ? 'direct' : 'gateway';
    localStorage.setItem('ecoclean_routing_mode', routingMode);
    showToast(
        routingMode === 'direct'
            ? 'Routing via Direct Server Ports (:8081-:8084)'
            : `Routing via API Gateway (${gatewayUrl})`,
        'info'
    );
    if (window.onPageRefresh) window.onPageRefresh();
}

function toggleDemoFallbackMode(enabled) {
    demoFallbackEnabled = Boolean(enabled);
    localStorage.setItem('ecoclean_demo_fallback', String(demoFallbackEnabled));
    if (window.onPageRefresh) window.onPageRefresh();
}

async function performLogin(username, password) {
    const res = await apiRequest('auth', '/auth/login', {
        method: 'POST',
        auth: false,
        body: { username, password }
    });

    if (res.ok && res.data?.token) {
        authToken = res.data.token;
        currentUser = res.data;
        localStorage.setItem('ecoclean_token', authToken);
        localStorage.setItem('ecoclean_user', JSON.stringify(currentUser));
        showToast(`Signed in as ${res.data.username} (${res.data.role})`);
        return { ok: true, data: res.data };
    }

    if (res.networkError && demoFallbackEnabled) {
        const userRole = username.includes('driver') ? 'DRIVER' : 'ADMIN';
        authToken = 'demo-offline-token';
        currentUser = {
            id: username === 'driver2' ? 3 : username === 'driver1' ? 2 : 1,
            username,
            role: userRole,
            fullName: userRole === 'DRIVER' ? username : 'Municipal Waste Operator'
        };
        localStorage.setItem('ecoclean_token', authToken);
        localStorage.setItem('ecoclean_user', JSON.stringify(currentUser));
        showToast(`[Demo] Signed in as ${username} (${userRole})`, 'warn');
        return { ok: true, data: currentUser };
    }

    const reason = res.networkError ? `Cannot reach Auth Server (${getBaseUrl('auth')})` : (res.data?.message || 'Invalid credentials');
    showToast(`Login failed (${res.status || 'OFFLINE'}): ${reason}`, 'error');
    return { ok: false };
}

async function quickSignInAs(username, password) {
    const result = await performLogin(username, password);
    if (result.ok) {
        if (window.onPageRefresh) await window.onPageRefresh();
        else location.reload();
    }
}

function logoutAndRefresh() {
    authToken = '';
    currentUser = null;
    localStorage.removeItem('ecoclean_token');
    localStorage.removeItem('ecoclean_user');
    showToast('Signed out.', 'info');
    if (window.onPageRefresh) window.onPageRefresh();
    else location.reload();
}

function renderAuthGate(containerId, serverTitle) {
    const el = document.getElementById(containerId);
    if (!el) return;
    el.innerHTML = `
        <div class="auth-gate-card">
            <div class="auth-gate-icon"><i class="fa-solid fa-lock"></i></div>
            <h3>Authentication Required for ${escapeHtml(serverTitle)}</h3>
            <p>
                Spring Cloud Gateway &amp; downstream security block unauthenticated requests (<code>401 Unauthorized</code>).
                Sign in with an <strong>ADMIN</strong> or <strong>DRIVER</strong> account to load live server data according to your role.
            </p>
            <div class="auth-gate-actions">
                <button type="button" class="btn btn-primary" onclick="quickSignInAs('admin', 'admin123')">
                    <i class="fa-solid fa-user-shield"></i> Sign In as ADMIN
                </button>
                <button type="button" class="btn btn-accent" onclick="quickSignInAs('driver1', 'driver123')">
                    <i class="fa-solid fa-truck"></i> Sign In as DRIVER 1
                </button>
                <button type="button" class="btn btn-outline" onclick="quickSignInAs('driver2', 'driver123')">
                    <i class="fa-solid fa-truck"></i> Sign In as DRIVER 2
                </button>
                <a href="index.html" class="btn btn-outline">Open Auth Portal</a>
            </div>
        </div>
    `;
}
