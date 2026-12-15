window.TFApp = {
    user: null,
    activeRoute: 'dashboard',
    searchQuery: '',
    opsOpen: true,
    adminOpen: true,

    async init() {
        this.bindShortcuts();
        try {
            const me = await TFApi.get('/api/auth/me');
            this.onAuthenticated(me);
        } catch {
            this.renderLogin();
        }
    },

    renderLogin() {
        this.user = null;
        TFAuthView.render(document.getElementById('tf-root'), (u) => this.onAuthenticated(u));
    },

    onAuthenticated(user) {
        if (!user || !user.name) {
            this.renderLogin();
            return;
        }
        this.user = user;
        this.activeRoute = user.admin ? 'dashboard' : 'my-tasks';
        this.searchQuery = '';
        try {
            this.renderShell();
        } catch (err) {
            const root = document.getElementById('tf-root');
            if (root) {
                root.innerHTML = `<div class="card empty-state" style="max-width:520px;margin:40px auto;">
                    <div class="card-title" style="margin-bottom:8px;">Unable to open workspace</div>
                    <p style="margin-bottom:14px;">${this.esc(err.message)}</p>
                    <button type="button" class="btn-primary" onclick="TFApp.logout()">Back to Login</button>
                </div>`;
            }
        }
    },

    navigate(route) {
        this.activeRoute = route;
        this.renderShell();
    },

    async logout() {
        try { await TFApi.post('/api/auth/logout', {}); } catch { /* ignore */ }
        this.renderLogin();
    },

    renderShell() {
        const root = document.getElementById('tf-root');
        const isAdmin = this.user.admin;
        const titles = {
            dashboard: 'Dashboard', employees: 'Employees', 'order-tracking': 'Order Tracking',
            orders: 'Orders', ebilling: 'E-Billing', tasks: 'Tasks', materials: 'Materials', calendar: 'Calendar',
            statistics: 'Statistics', chats: 'Chats', notifications: 'Notifications',
            settings: 'Settings', 'my-tasks': 'My Tasks'
        };

        root.innerHTML = `
        <div class="app-shell">
            <aside class="sidebar">
                <div class="brand-row">
                    <div class="brand-badge">T</div>
                    <div class="brand-name">TextileFlow</div>
                </div>
                <button type="button" id="tf-logout-btn" class="logout-btn">${TFIcons.logout()} Log out</button>
                <nav class="nav-list">${isAdmin ? this.adminNavHtml() : this.workerNavHtml()}</nav>
            </aside>

            <main class="main-area">
                <header class="topbar">
                    <h1 class="page-title">${titles[this.activeRoute] || 'Dashboard'}</h1>
                    <div class="topbar-right">
                        <div class="search-box">
                            ${TFIcons.search()}
                            <input id="tf-global-search" type="text" placeholder="Search" value="${this.esc(this.searchQuery)}">
                            <span class="search-shortcut">/</span>
                        </div>
                        <button type="button" id="tf-bell-btn" class="icon-circle-btn" title="Notifications">
                            ${TFIcons.bell()}
                            <span id="tf-bell-dot" class="notif-dot" style="display:none;"></span>
                        </button>
                        <div class="user-chip" id="tf-user-chip" title="Settings">
                            <span class="avatar-circle">${this.esc(this.user.name.charAt(0).toUpperCase())}</span>
                            <span class="user-name-label">${this.esc(this.user.name)}</span>
                        </div>
                    </div>
                </header>
                <section id="tf-canvas" class="content-canvas"></section>
            </main>
        </div>`;

        document.getElementById('tf-logout-btn').onclick = () => this.logout();
        document.getElementById('tf-bell-btn').onclick = () => this.navigate('notifications');
        document.getElementById('tf-user-chip').onclick = () => this.navigate('settings');

        const searchEl = document.getElementById('tf-global-search');
        searchEl.oninput = () => { this.searchQuery = searchEl.value; this.renderActiveView(); };

        document.querySelectorAll('[data-route]').forEach(btn => {
            btn.onclick = () => this.navigate(btn.dataset.route);
        });
        const opsToggle = document.getElementById('tf-toggle-ops');
        if (opsToggle) opsToggle.onclick = () => { this.opsOpen = !this.opsOpen; this.renderShell(); };
        const adminToggle = document.getElementById('tf-toggle-admin');
        if (adminToggle) adminToggle.onclick = () => { this.adminOpen = !this.adminOpen; this.renderShell(); };

        this.refreshUnreadBadge();
        this.renderActiveView();
    },

    adminNavHtml() {
        const item = (route, icon, label, indented = false) => `
            <button type="button" class="nav-item ${indented ? 'indented' : ''} ${this.activeRoute === route ? 'active' : ''}" data-route="${route}">
                ${icon} <span>${label}</span>
            </button>`;
        return `
            ${item('dashboard', TFIcons.dashboard(), 'Dashboard')}
            ${item('employees', TFIcons.employees(), 'Employees')}
            <button type="button" id="tf-toggle-ops" class="nav-group-header">
                <span class="nav-group-left">${TFIcons.briefcase()} Operations</span>
                ${this.opsOpen ? TFIcons.chevronDown() : TFIcons.chevronRight()}
            </button>
            ${this.opsOpen ? `
                ${item('order-tracking', TFIcons.tracking(), 'Order Tracking', true)}
                ${item('orders', TFIcons.orders(), 'Orders', true)}
                ${item('ebilling', TFIcons.billing(), 'E-Billing', true)}
                ${item('tasks', TFIcons.tasks(), 'Tasks', true)}
                ${item('materials', TFIcons.materials(), 'Materials', true)}
                ${item('calendar', TFIcons.calendar(), 'Calendar', true)}
            ` : ''}
            <button type="button" id="tf-toggle-admin" class="nav-group-header">
                <span class="nav-group-left">${TFIcons.shield()} Administration</span>
                ${this.adminOpen ? TFIcons.chevronDown() : TFIcons.chevronRight()}
            </button>
            ${this.adminOpen ? `
                ${item('statistics', TFIcons.stats(), 'Statistics', true)}
                ${item('chats', TFIcons.chats(), 'Chats', true)}
                ${item('notifications', TFIcons.bell(), 'Notifications', true)}
                ${item('settings', TFIcons.settings(), 'Settings', true)}
            ` : ''}
        `;
    },

    workerNavHtml() {
        const item = (route, icon, label) => `
            <button type="button" class="nav-item ${this.activeRoute === route ? 'active' : ''}" data-route="${route}">
                ${icon} <span>${label}</span>
            </button>`;
        return `
            ${item('dashboard', TFIcons.dashboard(), 'Dashboard')}
            ${item('my-tasks', TFIcons.tasks(), 'My Tasks')}
            ${item('order-tracking', TFIcons.tracking(), 'Order Tracking')}
            ${this.user.role === 'RETAILER' ? item('ebilling', TFIcons.billing(), 'E-Billing') : ''}
            ${item('chats', TFIcons.chats(), 'Chats')}
            ${item('calendar', TFIcons.calendar(), 'Calendar')}
            ${item('notifications', TFIcons.bell(), 'Notifications')}
            ${item('settings', TFIcons.settings(), 'Settings')}
        `;
    },

    async renderActiveView() {
        const canvas = document.getElementById('tf-canvas');
        if (!canvas) return;
        const q = this.searchQuery;
        try {
            switch (this.activeRoute) {
                case 'dashboard': await TFAdminViews.renderDashboard(canvas, q); break;
                case 'employees': await TFAdminViews.renderEmployees(canvas, q); break;
                case 'orders': await TFAdminViews.renderOrders(canvas, q); break;
                case 'ebilling': await TFAdminViews.renderBilling(canvas, q); break;
                case 'tasks': await TFAdminViews.renderTasks(canvas, q); break;
                case 'materials': await TFAdminViews.renderMaterials(canvas, q); break;
                case 'statistics': await TFAdminViews.renderStatistics(canvas); break;
                case 'order-tracking': await TFSharedViews.renderOrderTracking(canvas, q); break;
                case 'calendar': await TFSharedViews.renderCalendar(canvas); break;
                case 'chats': await TFSharedViews.renderChats(canvas, q); break;
                case 'notifications': await TFSharedViews.renderNotifications(canvas, q); break;
                case 'settings': await TFSharedViews.renderSettings(canvas); break;
                case 'my-tasks': await TFSharedViews.renderMyTasks(canvas, q); break;
                default: await TFAdminViews.renderDashboard(canvas, q);
            }
        } catch (err) {
            canvas.innerHTML = `<div class="card empty-state">Unable to load view: ${this.esc(err.message)}</div>`;
        }
    },

    async refreshUnreadBadge() {
        try {
            const res = await TFApi.get('/api/notifications/unread-count');
            const dot = document.getElementById('tf-bell-dot');
            if (dot) dot.style.display = res.count > 0 ? 'block' : 'none';
        } catch { /* ignore */ }
    },

    bindShortcuts() {
        window.addEventListener('keydown', (e) => {
            if (e.key === '/' && document.activeElement.tagName !== 'INPUT' && document.activeElement.tagName !== 'TEXTAREA') {
                const search = document.getElementById('tf-global-search');
                if (search) { e.preventDefault(); search.focus(); }
            } else if (e.key === 'Escape') {
                this.closeModal();
            }
        });
    },

    openModal(title, bodyHtml) {
        const modalRoot = document.getElementById('tf-modal-root');
        modalRoot.innerHTML = `
            <div class="modal-backdrop" id="tf-modal-backdrop">
                <div class="modal-card">
                    <div class="modal-header">
                        <div class="modal-title">${this.esc(title)}</div>
                        <button type="button" class="btn-soft" style="padding:4px 10px;" onclick="TFApp.closeModal()">&times;</button>
                    </div>
                    <div>${bodyHtml}</div>
                </div>
            </div>
        `;
        document.getElementById('tf-modal-backdrop').onclick = (e) => { if (e.target.id === 'tf-modal-backdrop') this.closeModal(); };
    },

    closeModal() {
        const modalRoot = document.getElementById('tf-modal-root');
        if (modalRoot) modalRoot.innerHTML = '';
    },

    toast(message, isError = false) {
        const root = document.getElementById('tf-toast-root');
        if (!root) return;
        const el = document.createElement('div');
        el.className = `toast ${isError ? 'error' : ''}`;
        el.textContent = message;
        root.appendChild(el);
        setTimeout(() => el.remove(), 3200);
    },

    formatShortDate(iso) {
        if (!iso) return '';
        const [y, m, d] = iso.split('-').map(Number);
        return new Date(y, m - 1, d).toLocaleDateString('en-GB', { day: 'numeric', month: 'short' });
    },

    esc(str) {
        if (str === null || str === undefined) return '';
        return String(str).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    }
};

document.addEventListener('DOMContentLoaded', () => TFApp.init());
