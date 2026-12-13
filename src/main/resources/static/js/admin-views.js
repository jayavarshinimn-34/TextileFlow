window.TFAdminViews = {
    dashState: { period: 'MONTHLY', customDate: '', employeeId: '' },
    empFilter: 'ALL',
    orderFilter: 'ALL',
    taskFilter: 'ALL',
    matFilter: 'ALL',
    statsRange: 'MONTHLY',

    async renderDashboard(container, searchQuery = '') {
        const params = new URLSearchParams();
        params.set('period', this.dashState.period);
        if (this.dashState.customDate) params.set('customDate', this.dashState.customDate);
        if (this.dashState.employeeId) params.set('employeeId', this.dashState.employeeId);

        const [data, empOptions] = await Promise.all([
            TFApi.get(`/api/dashboard?${params.toString()}`),
            TFApi.get('/api/employees/brief')
        ]);

        const meena = empOptions.find(e => e.name.toLowerCase() === 'meena');
        const ravi = empOptions.find(e => e.name.toLowerCase() === 'ravi');
        const isAdmin = TFApp.user.admin;

        const q = searchQuery.toLowerCase();
        const deadlines = data.upcomingDeadlines.filter(d =>
            !q || d.orderName.toLowerCase().includes(q) || d.stageLabel.toLowerCase().includes(q) || d.assigneeName.toLowerCase().includes(q)
        );
        const updates = data.latestUpdates.filter(u =>
            !q || u.message.toLowerCase().includes(q) || (u.subtext && u.subtext.toLowerCase().includes(q))
        );

        container.innerHTML = `
            <div class="filter-toolbar">
                <div class="pill-bar">
                    ${['TODAY', 'YESTERDAY', 'WEEKLY', 'MONTHLY'].map(p => `
                        <button type="button" class="pill-tab ${this.dashState.period === p ? 'active' : ''}" data-period="${p}">
                            ${p.charAt(0) + p.slice(1).toLowerCase()}
                        </button>
                    `).join('')}
                    <button type="button" id="tf-date-btn" class="pill-tab ${this.dashState.period === 'CUSTOM' ? 'active' : ''}">
                        ${TFIcons.calendar()}
                        <span>${this.dashState.customDate || 'Select date'}</span>
                        <input id="tf-dash-date" type="date" value="${this.dashState.customDate}" style="position:absolute;opacity:0;width:1px;height:1px;pointer-events:none;">
                    </button>
                </div>

                ${isAdmin ? `
                <div class="pill-bar">
                    <button type="button" class="pill-tab ${!this.dashState.employeeId ? 'active' : ''}" data-emp="">All</button>
                    ${meena ? `<button type="button" class="pill-tab ${String(this.dashState.employeeId) === String(meena.id) ? 'active' : ''}" data-emp="${meena.id}">
                        <span class="avatar-circle soft" style="width:22px;height:22px;font-size:11px;">M</span> Meena
                    </button>` : ''}
                    ${ravi ? `<button type="button" class="pill-tab ${String(this.dashState.employeeId) === String(ravi.id) ? 'active' : ''}" data-emp="${ravi.id}">Ravi</button>` : ''}
                    <select id="tf-dash-emp" class="pill-select">
                        <option value="">Select</option>
                        ${empOptions.map(e => `<option value="${e.id}" ${String(this.dashState.employeeId) === String(e.id) ? 'selected' : ''}>${TFApp.esc(e.name)} (${TFApp.esc(e.roleLabel)})</option>`).join('')}
                    </select>
                </div>` : ''}
            </div>

            <div class="kpi-grid-4">
                <div class="kpi-card">
                    <div class="kpi-value">${data.activeOrders}</div>
                    <div class="kpi-label">${TFIcons.orders()} Active orders</div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-value">${data.employeesCount}</div>
                    <div class="kpi-label">${TFIcons.employees()} Employees</div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-value">${data.overdueTasks}</div>
                    <div class="kpi-label">${TFIcons.warning()} Overdue tasks</div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-value">${data.currentTasks}</div>
                    <div class="kpi-label">${TFIcons.tasks()} Current tasks</div>
                </div>
            </div>

            <div class="grid-2">
                <div class="card">
                    <div class="card-header"><div class="card-title">Production goal</div></div>
                    <div class="gauge-wrap">${this.renderGaugeSvg(data.achievedMeters, data.targetMeters, data.goalPercent)}</div>
                </div>

                <div class="card">
                    <div class="card-header"><div class="card-title">Output by stage</div></div>
                    <div class="stage-matrix">
                        ${data.outputByStage.map(s => this.renderStageMatrixRow(s)).join('')}
                        <div class="month-axis">
                            <div></div>
                            <div class="month-labels">
                                <span>Jan</span><span>Feb</span><span>Mar</span><span>Apr</span><span>May</span><span>Jun</span>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <div class="grid-2">
                <div class="card">
                    <div class="card-header">
                        <div class="card-title">Upcoming deadlines</div>
                        <span style="color:var(--teal-700);">${TFIcons.calendar()}</span>
                    </div>
                    <div class="sub-list">
                        ${deadlines.length === 0 ? '<div class="empty-state">No upcoming deadlines</div>' : deadlines.map((d, idx) => `
                            ${idx === 0 ? `<div style="font-size:12px;color:var(--slate-500);margin-bottom:2px;">${TFApp.esc(d.groupLabel)}</div>` : ''}
                            <div class="list-item-box">
                                <div class="list-item-left">
                                    <span class="avatar-circle soft" style="width:30px;height:30px;">${TFIcons.tracking()}</span>
                                    <div>
                                        <div class="list-item-title">${TFApp.esc(d.stageLabel)}, ${TFApp.esc(d.orderName)}</div>
                                        <div class="list-item-sub">${TFApp.esc(d.assigneeName)}</div>
                                    </div>
                                </div>
                                <div class="list-item-right">${TFApp.esc(d.dueLabel)}</div>
                            </div>
                        `).join('')}
                    </div>
                </div>

                <div class="card">
                    <div class="card-header">
                        <div class="card-title">Latest updates</div>
                        <button type="button" class="link-btn" onclick="TFApp.navigate('notifications')">See All</button>
                    </div>
                    <div class="sub-list">
                        ${updates.length === 0 ? '<div class="empty-state">No recent updates</div>' : updates.map(u => `
                            <div class="list-item-box">
                                <div class="list-item-left">
                                    <span class="avatar-circle soft" style="width:32px;height:32px;">${TFApp.esc((u.actorName || 'S').charAt(0).toUpperCase())}</span>
                                    <div>
                                        <div class="list-item-title">${TFApp.esc(u.message)}</div>
                                        <div class="list-item-sub">${TFApp.esc(u.subtext || u.badgeLabel)}</div>
                                    </div>
                                </div>
                                <div class="list-item-right">${TFApp.esc(u.relativeTime)}</div>
                            </div>
                        `).join('')}
                    </div>
                </div>
            </div>
        `;

        container.querySelectorAll('[data-period]').forEach(btn => {
            btn.onclick = () => {
                this.dashState.period = btn.dataset.period;
                this.dashState.customDate = '';
                this.renderDashboard(container, searchQuery);
            };
        });

        const dateBtn = document.getElementById('tf-date-btn');
        const dateInput = document.getElementById('tf-dash-date');
        if (dateBtn && dateInput) {
            dateBtn.onclick = () => {
                if (typeof dateInput.showPicker === 'function') dateInput.showPicker();
                else dateInput.click();
            };
            dateInput.onchange = () => {
                if (dateInput.value) {
                    this.dashState.period = 'CUSTOM';
                    this.dashState.customDate = dateInput.value;
                    this.renderDashboard(container, searchQuery);
                }
            };
        }

        container.querySelectorAll('[data-emp]').forEach(btn => {
            btn.onclick = () => {
                this.dashState.employeeId = btn.dataset.emp;
                this.renderDashboard(container, searchQuery);
            };
        });

        const empSelect = document.getElementById('tf-dash-emp');
        if (empSelect) {
            empSelect.onchange = () => {
                this.dashState.employeeId = empSelect.value;
                this.renderDashboard(container, searchQuery);
            };
        }
    },

    renderGaugeSvg(achieved, target, percent) {
        const totalTicks = 28;
        const filledTicks = Math.round((Math.min(100, percent) / 100) * totalTicks);
        const cx = 160, cy = 152, rInner = 92, rOuter = 114;
        let ticks = '';
        for (let i = 0; i < totalTicks; i++) {
            const angleDeg = 180 + (i / (totalTicks - 1)) * 180;
            const rad = (angleDeg * Math.PI) / 180;
            const x1 = (cx + rInner * Math.cos(rad)).toFixed(1);
            const y1 = (cy + rInner * Math.sin(rad)).toFixed(1);
            const x2 = (cx + rOuter * Math.cos(rad)).toFixed(1);
            const y2 = (cy + rOuter * Math.sin(rad)).toFixed(1);
            const color = i < filledTicks ? '#0D9488' : '#E2E8F0';
            ticks += `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${color}" stroke-width="5.5" stroke-linecap="round"/>`;
        }
        return `
        <svg width="320" height="190" viewBox="0 0 320 190">
            ${ticks}
            <text x="34" y="176" font-size="11" fill="#64748B">0</text>
            <text x="72" y="102" font-size="11" fill="#64748B">25</text>
            <text x="153" y="74" font-size="11" fill="#64748B">50</text>
            <text x="234" y="102" font-size="11" fill="#64748B">75</text>
            <text x="268" y="176" font-size="11" fill="#64748B">100</text>
            <text x="160" y="136" text-anchor="middle" font-size="28" font-weight="700" fill="#0F1E36">${achieved.toLocaleString()} m</text>
            <text x="160" y="158" text-anchor="middle" font-size="12.5" fill="#64748B">out of ${target.toLocaleString()} m</text>
        </svg>`;
    },

    renderStageMatrixRow(series) {
        const colorMap = { DYEING: '#BE123C', WEAVING: '#162B4D', FINISHING: '#0D9488' };
        const dotColor = colorMap[series.stage] || '#0D9488';
        const maxVal = Math.max(1, ...series.monthly.map(m => m.meters));

        const dotsHtml = series.monthly.map(m => {
            const size = m.meters === 0 ? 5 : Math.round(6 + (m.meters / maxVal) * 13);
            return `
            <div title="${series.stageLabel} - ${m.month}: ${m.meters} m" style="display:flex;align-items:center;gap:4px;">
                <span style="width:4px;height:4px;border-radius:50%;background:${dotColor};opacity:0.45;"></span>
                <span style="width:${size}px;height:${size}px;border-radius:50%;background:${dotColor};display:inline-block;"></span>
                <span style="width:4px;height:4px;border-radius:50%;background:${dotColor};opacity:0.45;"></span>
            </div>`;
        }).join('');

        return `
        <div class="stage-matrix-row">
            <div>
                <div class="stage-metric-label">${TFApp.esc(series.stageLabel)}</div>
                <div class="stage-metric-value">${series.totalMeters.toLocaleString()} m</div>
            </div>
            <div class="dots-row">${dotsHtml}</div>
        </div>`;
    },

    async renderEmployees(container, searchQuery = '') {
        const url = this.empFilter === 'ALL' ? '/api/employees' : `/api/employees?role=${this.empFilter}`;
        const employees = await TFApi.get(url);
        const q = searchQuery.toLowerCase();
        const rows = employees.filter(e =>
            !q || e.name.toLowerCase().includes(q) || e.roleLabel.toLowerCase().includes(q) || (e.phone && e.phone.toLowerCase().includes(q))
        );

        const roleTabs = [
            { key: 'ALL', label: 'All' },
            { key: 'WEAVER', label: 'Weaver' },
            { key: 'DYER', label: 'Dyer' },
            { key: 'SUPPLIER', label: 'Supplier' },
            { key: 'GARMENT_UNIT', label: 'Garment unit' },
            { key: 'RETAILER', label: 'Retailer' }
        ];

        container.innerHTML = `
            <div class="filter-toolbar">
                <div class="pill-bar">
                    ${roleTabs.map(t => `<button type="button" class="pill-tab ${this.empFilter === t.key ? 'active' : ''}" data-emp-filter="${t.key}">${t.label}</button>`).join('')}
                </div>
                <button type="button" id="tf-add-emp-btn" class="btn-pill-cta">+ Add employee</button>
            </div>

            <div class="table-card">
                <table class="data-table">
                    <thead>
                        <tr><th>Name</th><th>Role</th><th>Phone</th><th>Tasks</th><th>Status</th><th>Actions</th></tr>
                    </thead>
                    <tbody>
                        ${rows.length === 0 ? '<tr><td colspan="6" class="empty-state">No employees found</td></tr>' : rows.map(e => `
                        <tr>
                            <td>
                                <div class="cell-user">
                                    <span class="avatar-circle soft">${TFApp.esc(e.name.charAt(0).toUpperCase())}</span>
                                    <span class="cell-strong">${TFApp.esc(e.name)}</span>
                                </div>
                            </td>
                            <td><span class="stage-pill stage-${e.role}">${TFApp.esc(e.roleLabel)}</span></td>
                            <td>${TFApp.esc(e.phone || '—')}</td>
                            <td>${e.taskCount}</td>
                            <td>${this.statusBadge(e.status, e.statusLabel)}</td>
                            <td>
                                <div class="action-links">
                                    <button type="button" class="action-link" data-edit-emp="${e.id}">Edit</button>
                                    <span>·</span>
                                    <button type="button" class="action-link danger" data-del-emp="${e.id}">Delete</button>
                                </div>
                            </td>
                        </tr>`).join('')}
                    </tbody>
                </table>
            </div>
        `;

        container.querySelectorAll('[data-emp-filter]').forEach(btn => {
            btn.onclick = () => { this.empFilter = btn.dataset.empFilter; this.renderEmployees(container, searchQuery); };
        });
        document.getElementById('tf-add-emp-btn').onclick = () => this.openEmployeeModal(null, () => this.renderEmployees(container, searchQuery));
        container.querySelectorAll('[data-edit-emp]').forEach(btn => {
            btn.onclick = () => this.openEmployeeModal(employees.find(x => String(x.id) === btn.dataset.editEmp), () => this.renderEmployees(container, searchQuery));
        });
        container.querySelectorAll('[data-del-emp]').forEach(btn => {
            btn.onclick = async () => {
                if (!confirm('Delete this employee? Their assigned tasks will become Unassigned.')) return;
                try {
                    await TFApi.del(`/api/employees/${btn.dataset.delEmp}`);
                    TFApp.toast('Employee deleted');
                    this.renderEmployees(container, searchQuery);
                } catch (err) {
                    TFApp.toast(err.message, true);
                }
            };
        });
    },

    openEmployeeModal(emp, onSaved) {
        const isEdit = !!emp;
        TFApp.openModal(isEdit ? 'Edit employee' : 'Add employee', `
            <form id="tf-emp-form">
                <div class="form-group">
                    <label class="form-label">Name</label>
                    <input id="ef-name" class="form-input" value="${isEdit ? TFApp.esc(emp.name) : ''}" required>
                </div>
                <div class="form-group">
                    <label class="form-label">Email</label>
                    <input id="ef-email" type="email" class="form-input" value="${isEdit ? TFApp.esc(emp.email) : ''}" required>
                </div>
                <div class="form-group">
                    <label class="form-label">Phone</label>
                    <input id="ef-phone" class="form-input" value="${isEdit ? TFApp.esc(emp.phone || '') : ''}" placeholder="98XXX 00000">
                </div>
                <div class="grid-2">
                    <div class="form-group">
                        <label class="form-label">Role</label>
                        <select id="ef-role" class="form-select">
                            ${['WEAVER', 'DYER', 'SUPPLIER', 'GARMENT_UNIT', 'RETAILER'].map(r =>
                                `<option value="${r}" ${isEdit && emp.role === r ? 'selected' : ''}>${r.replace('_', ' ')}</option>`
                            ).join('')}
                        </select>
                    </div>
                    <div class="form-group">
                        <label class="form-label">Status</label>
                        <select id="ef-status" class="form-select">
                            ${['ACTIVE', 'DELAYED', 'IDLE'].map(s =>
                                `<option value="${s}" ${isEdit && emp.status === s ? 'selected' : ''}>${s.charAt(0) + s.slice(1).toLowerCase()}</option>`
                            ).join('')}
                        </select>
                    </div>
                </div>
                <div class="form-group">
                    <label class="form-label">${isEdit ? 'New password (optional)' : 'Initial password'}</label>
                    <input id="ef-pass" type="password" class="form-input" placeholder="${isEdit ? 'Leave blank to keep existing' : 'Default: password123'}">
                </div>
                <div class="modal-actions">
                    <button type="button" class="btn-soft" onclick="TFApp.closeModal()">Cancel</button>
                    <button type="submit" class="btn-primary">${isEdit ? 'Save changes' : 'Add employee'}</button>
                </div>
            </form>
        `);
        document.getElementById('tf-emp-form').onsubmit = async (e) => {
            e.preventDefault();
            const payload = {
                name: document.getElementById('ef-name').value.trim(),
                email: document.getElementById('ef-email').value.trim(),
                phone: document.getElementById('ef-phone').value.trim(),
                role: document.getElementById('ef-role').value,
                status: document.getElementById('ef-status').value,
                password: document.getElementById('ef-pass').value
            };
            try {
                if (isEdit) {
                    await TFApi.put(`/api/employees/${emp.id}`, payload);
                    TFApp.toast('Employee updated');
                } else {
                    await TFApi.post('/api/employees', payload);
                    TFApp.toast('Employee added');
                }
                TFApp.closeModal();
                onSaved();
            } catch (err) {
                TFApp.toast(err.message, true);
            }
        };
    },

    async renderOrders(container, searchQuery = '') {
        const url = this.orderFilter === 'ALL' ? '/api/orders' : `/api/orders?status=${this.orderFilter}`;
        const orders = await TFApi.get(url);
        const q = searchQuery.toLowerCase();
        const rows = orders.filter(o => !q || o.name.toLowerCase().includes(q) || (o.description && o.description.toLowerCase().includes(q)));

        const tabs = [
            { key: 'ALL', label: 'All' },
            { key: 'ON_TRACK', label: 'On track' },
            { key: 'DELAYED', label: 'Delayed' },
            { key: 'COMPLETED', label: 'Completed' }
        ];

        container.innerHTML = `
            <div class="filter-toolbar">
                <div class="pill-bar">
                    ${tabs.map(t => `<button type="button" class="pill-tab ${this.orderFilter === t.key ? 'active' : ''}" data-order-filter="${t.key}">${t.label}</button>`).join('')}
                </div>
                <button type="button" id="tf-new-order-btn" class="btn-pill-cta">+ New order</button>
            </div>

            <div class="table-card">
                <table class="data-table">
                    <thead>
                        <tr><th>Order</th><th>Quantity</th><th>Due</th><th>Progress</th><th>Status</th><th>Actions</th></tr>
                    </thead>
                    <tbody>
                        ${rows.length === 0 ? '<tr><td colspan="6" class="empty-state">No orders found</td></tr>' : rows.map(o => `
                        <tr>
                            <td class="cell-strong">${TFApp.esc(o.name)}</td>
                            <td>${o.quantityMeters} m</td>
                            <td>${TFApp.formatShortDate(o.dueDate)}</td>
                            <td>
                                <div class="progress-stack">
                                    <div class="progress-track"><div class="progress-fill" style="width:${o.progressPercent}%"></div></div>
                                    <div class="progress-caption">${o.progressPercent}%</div>
                                </div>
                            </td>
                            <td>${this.statusBadge(o.status, o.statusLabel)}</td>
                            <td>
                                <div class="action-links">
                                    <button type="button" class="action-link" data-edit-order="${o.id}">Edit</button>
                                    <span>·</span>
                                    <button type="button" class="action-link danger" data-del-order="${o.id}">Delete</button>
                                </div>
                            </td>
                        </tr>`).join('')}
                    </tbody>
                </table>
            </div>
        `;

        container.querySelectorAll('[data-order-filter]').forEach(btn => {
            btn.onclick = () => { this.orderFilter = btn.dataset.orderFilter; this.renderOrders(container, searchQuery); };
        });
        document.getElementById('tf-new-order-btn').onclick = () => this.openOrderModal(null, () => this.renderOrders(container, searchQuery));
        container.querySelectorAll('[data-edit-order]').forEach(btn => {
            btn.onclick = () => this.openOrderModal(orders.find(x => String(x.id) === btn.dataset.editOrder), () => this.renderOrders(container, searchQuery));
        });
        container.querySelectorAll('[data-del-order]').forEach(btn => {
            btn.onclick = async () => {
                if (!confirm('Delete this order and all its pipeline tasks?')) return;
                try {
                    await TFApi.del(`/api/orders/${btn.dataset.delOrder}`);
                    TFApp.toast('Order deleted');
                    this.renderOrders(container, searchQuery);
                } catch (err) {
                    TFApp.toast(err.message, true);
                }
            };
        });
    },

    openOrderModal(order, onSaved) {
        const isEdit = !!order;
        const defaultDue = new Date(Date.now() + 21 * 86400000).toISOString().slice(0, 10);
        TFApp.openModal(isEdit ? 'Edit order' : 'New order', `
            <form id="tf-order-form">
                <div class="form-group">
                    <label class="form-label">Order name</label>
                    <input id="of-name" class="form-input" value="${isEdit ? TFApp.esc(order.name) : ''}" placeholder="e.g. Cotton saree batch" required>
                </div>
                <div class="form-group">
                    <label class="form-label">Description</label>
                    <input id="of-desc" class="form-input" value="${isEdit ? TFApp.esc(order.description || '') : ''}" placeholder="e.g. 100 m of cotton saree cloth">
                </div>
                <div class="grid-2">
                    <div class="form-group">
                        <label class="form-label">Quantity (m)</label>
                        <input id="of-qty" type="number" min="1" class="form-input" value="${isEdit ? order.quantityMeters : 100}" required>
                    </div>
                    <div class="form-group">
                        <label class="form-label">Due date</label>
                        <input id="of-due" type="date" class="form-input" value="${isEdit ? order.dueDate : defaultDue}" required>
                    </div>
                </div>
                ${isEdit ? `
                <div class="form-group">
                    <label class="form-label">Status</label>
                    <select id="of-status" class="form-select">
                        ${['ON_TRACK', 'DELAYED', 'COMPLETED', 'NOT_STARTED'].map(s =>
                            `<option value="${s}" ${order.status === s ? 'selected' : ''}>${s.replace('_', ' ')}</option>`
                        ).join('')}
                    </select>
                </div>` : `
                <label class="checkbox-row">
                    <input id="of-stages" type="checkbox" checked>
                    <span>Auto-create 5 production stages (Yarn to Retail)</span>
                </label>`}
                <div class="modal-actions">
                    <button type="button" class="btn-soft" onclick="TFApp.closeModal()">Cancel</button>
                    <button type="submit" class="btn-primary">${isEdit ? 'Save order' : 'Create order'}</button>
                </div>
            </form>
        `);
        document.getElementById('tf-order-form').onsubmit = async (e) => {
            e.preventDefault();
            const payload = {
                name: document.getElementById('of-name').value.trim(),
                description: document.getElementById('of-desc').value.trim(),
                quantityMeters: Number(document.getElementById('of-qty').value),
                dueDate: document.getElementById('of-due').value,
                status: isEdit ? document.getElementById('of-status').value : 'NOT_STARTED',
                createDefaultStages: isEdit ? false : document.getElementById('of-stages').checked
            };
            try {
                if (isEdit) {
                    await TFApi.put(`/api/orders/${order.id}`, payload);
                    TFApp.toast('Order updated');
                } else {
                    await TFApi.post('/api/orders', payload);
                    TFApp.toast('Order created');
                }
                TFApp.closeModal();
                onSaved();
            } catch (err) {
                TFApp.toast(err.message, true);
            }
        };
    },

    async renderTasks(container, searchQuery = '') {
        const url = this.taskFilter === 'ALL' ? '/api/tasks' : `/api/tasks?stage=${this.taskFilter}`;
        const [tasks, orders, employees] = await Promise.all([
            TFApi.get(url),
            TFApi.get('/api/orders'),
            TFApi.get('/api/employees')
        ]);
        const q = searchQuery.toLowerCase();
        const rows = tasks.filter(t => !q || t.orderName.toLowerCase().includes(q) || t.assigneeName.toLowerCase().includes(q) || t.stageLabel.toLowerCase().includes(q));

        const tabs = [
            { key: 'ALL', label: 'All' },
            { key: 'YARN_SUPPLY', label: 'Yarn supply' },
            { key: 'DYEING', label: 'Dyeing' },
            { key: 'WEAVING', label: 'Weaving' },
            { key: 'FINISHING', label: 'Finishing' },
            { key: 'RETAIL', label: 'Retail' }
        ];

        container.innerHTML = `
            <div class="filter-toolbar">
                <div class="pill-bar">
                    ${tabs.map(t => `<button type="button" class="pill-tab ${this.taskFilter === t.key ? 'active' : ''}" data-task-filter="${t.key}">${t.label}</button>`).join('')}
                </div>
                <button type="button" id="tf-assign-task-btn" class="btn-pill-cta">+ Assign task</button>
            </div>

            <div class="table-card">
                <table class="data-table">
                    <thead>
                        <tr><th>Task</th><th>Assigned to</th><th>Stage</th><th>Progress</th><th>Due</th><th>Status</th><th>Actions</th></tr>
                    </thead>
                    <tbody>
                        ${rows.length === 0 ? '<tr><td colspan="7" class="empty-state">No tasks found</td></tr>' : rows.map(t => `
                        <tr>
                            <td class="cell-strong">${TFApp.esc(t.orderName)}</td>
                            <td>
                                <div class="cell-user">
                                    <span class="avatar-circle soft">${TFApp.esc(t.assigneeName.charAt(0).toUpperCase())}</span>
                                    <span>${TFApp.esc(t.assigneeName)}</span>
                                </div>
                            </td>
                            <td><span class="stage-pill stage-${t.stage}">${TFApp.esc(t.stageLabel)}</span></td>
                            <td>
                                <div class="progress-stack">
                                    <div class="progress-track"><div class="progress-fill" style="width:${t.progressPercent}%"></div></div>
                                    <div class="progress-caption">${t.completedMeters} of ${t.targetMeters} m</div>
                                </div>
                            </td>
                            <td>${TFApp.formatShortDate(t.dueDate)}</td>
                            <td>${this.statusBadge(t.status, t.statusLabel)}</td>
                            <td>
                                <div class="action-links">
                                    <button type="button" class="action-link" data-edit-task="${t.id}">Reassign</button>
                                    <span>·</span>
                                    <button type="button" class="action-link danger" data-del-task="${t.id}">Delete</button>
                                </div>
                            </td>
                        </tr>`).join('')}
                    </tbody>
                </table>
            </div>
        `;

        container.querySelectorAll('[data-task-filter]').forEach(btn => {
            btn.onclick = () => { this.taskFilter = btn.dataset.taskFilter; this.renderTasks(container, searchQuery); };
        });
        document.getElementById('tf-assign-task-btn').onclick = () => this.openAssignTaskModal(orders, employees, () => this.renderTasks(container, searchQuery));
        container.querySelectorAll('[data-edit-task]').forEach(btn => {
            btn.onclick = () => this.openReassignModal(tasks.find(x => String(x.id) === btn.dataset.editTask), employees, () => this.renderTasks(container, searchQuery));
        });
        container.querySelectorAll('[data-del-task]').forEach(btn => {
            btn.onclick = async () => {
                if (!confirm('Delete this task?')) return;
                try {
                    await TFApi.del(`/api/tasks/${btn.dataset.delTask}`);
                    TFApp.toast('Task deleted');
                    this.renderTasks(container, searchQuery);
                } catch (err) {
                    TFApp.toast(err.message, true);
                }
            };
        });
    },

    openAssignTaskModal(orders, employees, onSaved) {
        if (!orders.length) { TFApp.toast('Create an order first.', true); return; }
        const defaultDue = new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10);
        TFApp.openModal('Assign task', `
            <form id="tf-assign-form">
                <div class="form-group">
                    <label class="form-label">Order</label>
                    <select id="at-order" class="form-select" required>
                        ${orders.map(o => `<option value="${o.id}">${TFApp.esc(o.name)} (${o.quantityMeters} m)</option>`).join('')}
                    </select>
                </div>
                <div class="grid-2">
                    <div class="form-group">
                        <label class="form-label">Stage</label>
                        <select id="at-stage" class="form-select">
                            <option value="YARN_SUPPLY">Yarn supply</option>
                            <option value="DYEING">Dyeing</option>
                            <option value="WEAVING">Weaving</option>
                            <option value="FINISHING">Finishing</option>
                            <option value="RETAIL">Retail</option>
                        </select>
                    </div>
                    <div class="form-group">
                        <label class="form-label">Assign to</label>
                        <select id="at-emp" class="form-select">
                            <option value="">Unassigned</option>
                            ${employees.map(e => `<option value="${e.id}">${TFApp.esc(e.name)} (${TFApp.esc(e.roleLabel)})</option>`).join('')}
                        </select>
                    </div>
                </div>
                <div class="grid-2">
                    <div class="form-group">
                        <label class="form-label">Target meters</label>
                        <input id="at-meters" type="number" min="1" class="form-input" value="${orders[0].quantityMeters}" required>
                    </div>
                    <div class="form-group">
                        <label class="form-label">Due date</label>
                        <input id="at-due" type="date" class="form-input" value="${defaultDue}" required>
                    </div>
                </div>
                <div class="modal-actions">
                    <button type="button" class="btn-soft" onclick="TFApp.closeModal()">Cancel</button>
                    <button type="submit" class="btn-primary">Assign task</button>
                </div>
            </form>
        `);
        document.getElementById('tf-assign-form').onsubmit = async (e) => {
            e.preventDefault();
            const empVal = document.getElementById('at-emp').value;
            try {
                await TFApi.post('/api/tasks', {
                    orderId: Number(document.getElementById('at-order').value),
                    assigneeId: empVal ? Number(empVal) : null,
                    stage: document.getElementById('at-stage').value,
                    targetMeters: Number(document.getElementById('at-meters').value),
                    dueDate: document.getElementById('at-due').value
                });
                TFApp.closeModal();
                TFApp.toast('Task assigned');
                onSaved();
            } catch (err) {
                TFApp.toast(err.message, true);
            }
        };
    },

    openReassignModal(task, employees, onSaved) {
        TFApp.openModal(`Update ${task.orderName} (${task.stageLabel})`, `
            <form id="tf-reassign-form">
                <div class="form-group">
                    <label class="form-label">Assignee</label>
                    <select id="rt-emp" class="form-select">
                        <option value="">Unassigned</option>
                        ${employees.map(e => `<option value="${e.id}" ${String(task.assigneeId) === String(e.id) ? 'selected' : ''}>${TFApp.esc(e.name)} (${TFApp.esc(e.roleLabel)})</option>`).join('')}
                    </select>
                </div>
                <div class="grid-2">
                    <div class="form-group">
                        <label class="form-label">Target meters</label>
                        <input id="rt-meters" type="number" min="1" class="form-input" value="${task.targetMeters}" required>
                    </div>
                    <div class="form-group">
                        <label class="form-label">Due date</label>
                        <input id="rt-due" type="date" class="form-input" value="${task.dueDate}" required>
                    </div>
                </div>
                <div class="modal-actions">
                    <button type="button" class="btn-soft" onclick="TFApp.closeModal()">Cancel</button>
                    <button type="submit" class="btn-primary">Save task</button>
                </div>
            </form>
        `);
        document.getElementById('tf-reassign-form').onsubmit = async (e) => {
            e.preventDefault();
            try {
                await TFApi.put(`/api/tasks/${task.id}`, {
                    assigneeId: document.getElementById('rt-emp').value || null,
                    dueDate: document.getElementById('rt-due').value,
                    targetMeters: Number(document.getElementById('rt-meters').value)
                });
                TFApp.closeModal();
                TFApp.toast('Task updated (downstream dates synced)');
                onSaved();
            } catch (err) {
                TFApp.toast(err.message, true);
            }
        };
    },

    async renderMaterials(container, searchQuery = '') {
        const url = this.matFilter === 'ALL' ? '/api/materials' : `/api/materials?stage=${this.matFilter}`;
        const items = await TFApi.get(url);
        const q = searchQuery.toLowerCase();
        const rows = items.filter(m => !q || m.name.toLowerCase().includes(q) || m.stageLabel.toLowerCase().includes(q));
        const sum = (fn) => items.reduce((acc, m) => acc + fn(m), 0);

        const tabs = [
            { key: 'ALL', label: 'All' },
            { key: 'DYEING', label: 'Dyeing' },
            { key: 'WEAVING', label: 'Weaving' },
            { key: 'FINISHING', label: 'Finishing' },
            { key: 'RETAIL', label: 'Retail' }
        ];

        container.innerHTML = `
            <div class="filter-toolbar">
                <div class="pill-bar">
                    ${tabs.map(t => `<button type="button" class="pill-tab ${this.matFilter === t.key ? 'active' : ''}" data-mat-filter="${t.key}">${t.label}</button>`).join('')}
                </div>
                <button type="button" id="tf-req-mat-btn" class="btn-pill-cta">+ Request material</button>
            </div>

            <div class="kpi-grid-4">
                <div class="kpi-card"><div class="kpi-value">${sum(m => m.receivedQty).toLocaleString()} kg</div><div class="kpi-label">${TFIcons.materials()} Received</div></div>
                <div class="kpi-card"><div class="kpi-value">${sum(m => m.usedQty).toLocaleString()} kg</div><div class="kpi-label">${TFIcons.tasks()} Used</div></div>
                <div class="kpi-card"><div class="kpi-value">${sum(m => m.leftQty).toLocaleString()} kg</div><div class="kpi-label">${TFIcons.orders()} Left</div></div>
                <div class="kpi-card"><div class="kpi-value">${sum(m => m.neededQty).toLocaleString()} kg</div><div class="kpi-label">${TFIcons.warning()} Needed</div></div>
            </div>

            <div class="table-card">
                <table class="data-table">
                    <thead>
                        <tr><th>Material</th><th>Stage</th><th>Received</th><th>Used</th><th>Left</th><th>Needed</th><th>Status</th><th>Actions</th></tr>
                    </thead>
                    <tbody>
                        ${rows.length === 0 ? '<tr><td colspan="8" class="empty-state">No materials found</td></tr>' : rows.map(m => `
                        <tr>
                            <td class="cell-strong">${TFApp.esc(m.name)}</td>
                            <td>${TFApp.esc(m.stageLabel)}</td>
                            <td>${m.receivedQty} ${TFApp.esc(m.unit)}</td>
                            <td>${m.usedQty} ${TFApp.esc(m.unit)}</td>
                            <td>${m.leftQty} ${TFApp.esc(m.unit)}</td>
                            <td>${m.neededQty === 0 ? '0' : `${m.neededQty} ${TFApp.esc(m.unit)}`}</td>
                            <td>${m.status === 'SHORTAGE' ? '<span class="badge-pill badge-danger">Shortage</span>' : '<span class="badge-pill badge-ok">OK</span>'}</td>
                            <td><button type="button" class="action-link" data-adj-mat="${m.id}">Adjust</button></td>
                        </tr>`).join('')}
                    </tbody>
                </table>
            </div>
        `;

        container.querySelectorAll('[data-mat-filter]').forEach(btn => {
            btn.onclick = () => { this.matFilter = btn.dataset.matFilter; this.renderMaterials(container, searchQuery); };
        });
        document.getElementById('tf-req-mat-btn').onclick = () => this.openRequestMaterialModal(() => this.renderMaterials(container, searchQuery));
        container.querySelectorAll('[data-adj-mat]').forEach(btn => {
            btn.onclick = () => this.openAdjustMaterialModal(items.find(x => String(x.id) === btn.dataset.adjMat), () => this.renderMaterials(container, searchQuery));
        });
    },

    openRequestMaterialModal(onSaved) {
        TFApp.openModal('Request material', `
            <form id="tf-mat-form">
                <div class="form-group"><label class="form-label">Material name</label><input id="mf-name" class="form-input" placeholder="e.g. Indigo vat dye" required></div>
                <div class="grid-2">
                    <div class="form-group">
                        <label class="form-label">Stage</label>
                        <select id="mf-stage" class="form-select"><option value="DYEING">Dyeing</option><option value="WEAVING">Weaving</option><option value="FINISHING">Finishing</option><option value="RETAIL">Retail</option></select>
                    </div>
                    <div class="form-group"><label class="form-label">Unit</label><input id="mf-unit" class="form-input" value="kg" required></div>
                </div>
                <div class="grid-2">
                    <div class="form-group"><label class="form-label">Received qty</label><input id="mf-recv" type="number" min="0" class="form-input" value="0" required></div>
                    <div class="form-group"><label class="form-label">Needed qty</label><input id="mf-need" type="number" min="0" class="form-input" value="25" required></div>
                </div>
                <div class="modal-actions">
                    <button type="button" class="btn-soft" onclick="TFApp.closeModal()">Cancel</button>
                    <button type="submit" class="btn-primary">Submit request</button>
                </div>
            </form>
        `);
        document.getElementById('tf-mat-form').onsubmit = async (e) => {
            e.preventDefault();
            try {
                await TFApi.post('/api/materials', {
                    name: document.getElementById('mf-name').value.trim(),
                    stage: document.getElementById('mf-stage').value,
                    unit: document.getElementById('mf-unit').value.trim(),
                    receivedQty: Number(document.getElementById('mf-recv').value),
                    usedQty: 0,
                    neededQty: Number(document.getElementById('mf-need').value)
                });
                TFApp.closeModal();
                TFApp.toast('Material request submitted');
                onSaved();
            } catch (err) { TFApp.toast(err.message, true); }
        };
    },

    openAdjustMaterialModal(mat, onSaved) {
        TFApp.openModal(`Adjust ${mat.name}`, `
            <form id="tf-adj-mat-form">
                <div class="grid-2">
                    <div class="form-group"><label class="form-label">Add received (${mat.unit})</label><input id="am-recv" type="number" min="0" class="form-input" value="0"></div>
                    <div class="form-group"><label class="form-label">Add used (${mat.unit})</label><input id="am-used" type="number" min="0" class="form-input" value="0"></div>
                </div>
                <div class="form-group"><label class="form-label">Needed qty (${mat.unit})</label><input id="am-need" type="number" min="0" class="form-input" value="${mat.neededQty}"></div>
                <div class="modal-actions">
                    <button type="button" class="btn-soft" onclick="TFApp.closeModal()">Cancel</button>
                    <button type="submit" class="btn-primary">Save stock</button>
                </div>
            </form>
        `);
        document.getElementById('tf-adj-mat-form').onsubmit = async (e) => {
            e.preventDefault();
            try {
                await TFApi.put(`/api/materials/${mat.id}/adjust`, {
                    addReceivedQty: Number(document.getElementById('am-recv').value || 0),
                    addUsedQty: Number(document.getElementById('am-used').value || 0),
                    setNeededQty: Number(document.getElementById('am-need').value || 0)
                });
                TFApp.closeModal();
                TFApp.toast('Material inventory updated');
                onSaved();
            } catch (err) { TFApp.toast(err.message, true); }
        };
    },

    async renderStatistics(container) {
        const stats = await TFApi.get(`/api/statistics?range=${this.statsRange}`);
        const stageColors = { DYEING: '#BE123C', WEAVING: '#162B4D', FINISHING: '#0D9488', RETAIL: '#4F46E5' };

        container.innerHTML = `
            <div class="filter-toolbar">
                <div class="pill-bar">
                    ${['WEEKLY', 'MONTHLY', 'YEARLY'].map(r => `
                        <button type="button" class="pill-tab ${this.statsRange === r ? 'active' : ''}" data-stat-range="${r}">${r.charAt(0) + r.slice(1).toLowerCase()}</button>
                    `).join('')}
                </div>
            </div>

            <div class="kpi-grid-4">
                <div class="kpi-card"><div class="kpi-value">${stats.onTimeRate}%</div><div class="kpi-label">${TFIcons.checkCircle()} On-time rate</div></div>
                <div class="kpi-card"><div class="kpi-value">${stats.avgTaskTimeDays} days</div><div class="kpi-label">${TFIcons.calendar()} Average task time</div></div>
                <div class="kpi-card"><div class="kpi-value">${stats.wastagePercent}%</div><div class="kpi-label">${TFIcons.warning()} Wastage</div></div>
                <div class="kpi-card"><div class="kpi-value">${stats.totalOutputMeters.toLocaleString()} m</div><div class="kpi-label">${TFIcons.stats()} Total output</div></div>
            </div>

            <div class="grid-2">
                <div class="card">
                    <div class="card-header"><div class="card-title">Output against target</div></div>
                    ${stats.outputAgainstTarget.map(s => `
                        <div class="stat-bar-row">
                            <span style="font-size:13.5px;color:var(--slate-600);">${TFApp.esc(s.stageLabel)}</span>
                            <div class="stat-bar-track"><div class="stat-bar-fill" style="width:${s.percent}%;background:${stageColors[s.stage] || '#0D9488'}"></div></div>
                            <span class="cell-strong" style="text-align:right;">${s.percent}%</span>
                        </div>
                    `).join('')}
                </div>

                <div class="card">
                    <div class="card-header"><div class="card-title">Workload per person</div></div>
                    ${stats.workloadPerPerson.map(p => `
                        <div class="stat-bar-row">
                            <span style="font-size:13.5px;color:var(--slate-600);">${TFApp.esc(p.name)}</span>
                            <div class="stat-bar-track"><div class="stat-bar-fill" style="width:${p.percent}%;background:var(--teal-600)"></div></div>
                            <span class="cell-strong" style="text-align:right;">${p.percent}%</span>
                        </div>
                    `).join('')}
                </div>
            </div>
        `;

        container.querySelectorAll('[data-stat-range]').forEach(btn => {
            btn.onclick = () => { this.statsRange = btn.dataset.statRange; this.renderStatistics(container); };
        });
    },

    statusBadge(status, label) {
        const cls = {
            ON_TRACK: 'badge-ok', ACTIVE: 'badge-ok', DONE: 'badge-ok',
            COMPLETED: 'badge-neutral', IDLE: 'badge-neutral', NOT_STARTED: 'badge-neutral',
            IN_PROGRESS: 'badge-warn', DELAYED: 'badge-danger'
        }[status] || 'badge-neutral';
        return `<span class="badge-pill ${cls}">${TFApp.esc(label || status)}</span>`;
    }
};
