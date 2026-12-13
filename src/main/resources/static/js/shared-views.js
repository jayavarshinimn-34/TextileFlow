window.TFSharedViews = {
    trackingFilter: 'ALL',
    selectedOrderId: null,
    calDate: new Date(new Date().getFullYear(), new Date().getMonth(), 1),
    chatState: { selectedThreadId: null },
    notifFilter: 'ALL',
    myTasksFilter: 'ALL',

    async renderOrderTracking(container, searchQuery = '') {
        const url = this.trackingFilter === 'ALL' ? '/api/orders' : `/api/orders?status=${this.trackingFilter}`;
        const orders = await TFApi.get(url);
        const q = searchQuery.toLowerCase();
        const filtered = orders.filter(o => !q || o.name.toLowerCase().includes(q) || (o.description && o.description.toLowerCase().includes(q)));

        if (!this.selectedOrderId || !filtered.some(o => o.id === this.selectedOrderId)) {
            this.selectedOrderId = filtered[0] ? filtered[0].id : null;
        }
        const selected = filtered.find(o => o.id === this.selectedOrderId) || null;

        const tabs = [
            { key: 'ALL', label: 'All' },
            { key: 'ON_TRACK', label: 'On track' },
            { key: 'DELAYED', label: 'Delayed' },
            { key: 'COMPLETED', label: 'Completed' }
        ];

        container.innerHTML = `
            <div class="filter-toolbar">
                <div class="pill-bar">
                    ${tabs.map(t => `<button type="button" class="pill-tab ${this.trackingFilter === t.key ? 'active' : ''}" data-trk-filter="${t.key}">${t.label}</button>`).join('')}
                </div>
            </div>

            <div class="tracking-grid">
                <div class="order-selector-list">
                    ${filtered.length === 0 ? '<div class="card empty-state">No orders match filter</div>' : filtered.map(o => `
                        <button type="button" class="order-selector-card ${selected && selected.id === o.id ? 'active' : ''}" data-select-order="${o.id}">
                            <div class="order-selector-top">
                                <span class="cell-strong">${TFApp.esc(o.name)}</span>
                                ${TFAdminViews.statusBadge(o.status, o.statusLabel)}
                            </div>
                            <div class="list-item-sub">${o.quantityMeters} m, ${o.status === 'COMPLETED' ? 'completed' : 'due ' + TFApp.formatShortDate(o.dueDate)}</div>
                        </button>
                    `).join('')}
                </div>

                <div class="card">
                    ${selected ? this.renderOrderPipelineDetail(selected) : '<div class="empty-state">Select an order to view stage progress.</div>'}
                </div>
            </div>
        `;

        container.querySelectorAll('[data-trk-filter]').forEach(btn => {
            btn.onclick = () => { this.trackingFilter = btn.dataset.trkFilter; this.renderOrderTracking(container, searchQuery); };
        });
        container.querySelectorAll('[data-select-order]').forEach(btn => {
            btn.onclick = () => { this.selectedOrderId = Number(btn.dataset.selectOrder); this.renderOrderTracking(container, searchQuery); };
        });
    },

    renderOrderPipelineDetail(order) {
        const stages = [
            { key: 'YARN_SUPPLY', label: 'Yarn supply', fallbackRole: 'Supplier' },
            { key: 'DYEING', label: 'Dyeing', fallbackRole: 'Dyer' },
            { key: 'WEAVING', label: 'Weaving', fallbackRole: 'Weaver' },
            { key: 'FINISHING', label: 'Finishing', fallbackRole: 'Unassigned' },
            { key: 'RETAIL', label: 'Retail', fallbackRole: 'Retailer' }
        ];
        const taskByStage = {};
        (order.stages || []).forEach(t => { taskByStage[t.stage] = t; });

        const stepsHtml = stages.map((st, idx) => {
            const t = taskByStage[st.key];
            let circleCls = '', circleInner = String(idx + 1), assignee = st.fallbackRole, statusLine = 'Waiting', dateLine = '', lineDone = false;

            if (t) {
                assignee = t.assigneeName || st.fallbackRole;
                if (t.status === 'DONE') {
                    circleCls = 'done'; circleInner = '&#10003;'; statusLine = 'Done';
                    dateLine = TFApp.formatShortDate(t.completedDate || t.dueDate); lineDone = true;
                } else if (t.status === 'DELAYED') {
                    circleCls = 'delayed'; statusLine = `${t.completedMeters} of ${t.targetMeters} m`;
                    dateLine = 'Due ' + TFApp.formatShortDate(t.dueDate);
                } else if (t.status === 'IN_PROGRESS') {
                    circleCls = 'active'; statusLine = `${t.completedMeters} of ${t.targetMeters} m`;
                    dateLine = 'Due ' + TFApp.formatShortDate(t.dueDate); lineDone = true;
                } else {
                    statusLine = 'Waiting'; dateLine = 'Due ' + TFApp.formatShortDate(t.dueDate);
                }
            } else if (order.status === 'COMPLETED') {
                circleCls = 'done'; circleInner = '&#10003;'; statusLine = 'Done'; lineDone = true;
            }

            return `
            <div class="pipeline-step ${lineDone ? 'done-line' : ''}">
                <div class="step-circle ${circleCls}">${circleInner}</div>
                <div class="step-title">${st.label}</div>
                <div class="step-meta">${TFApp.esc(assignee)}</div>
                <div class="step-highlight">${TFApp.esc(statusLine)}</div>
                ${dateLine ? `<div class="step-meta">${TFApp.esc(dateLine)}</div>` : ''}
            </div>`;
        }).join('');

        return `
            <div class="card-header">
                <div>
                    <div class="card-title" style="font-size:20px;">${TFApp.esc(order.name)}</div>
                    <div class="list-item-sub" style="margin-top:3px;">${TFApp.esc(order.description || '')}, due ${TFApp.formatShortDate(order.dueDate)}</div>
                </div>
                ${TFAdminViews.statusBadge(order.status, order.statusLabel)}
            </div>
            <div class="pipeline-row">${stepsHtml}</div>
            <div class="info-banner">Dates for the later stops update automatically if an earlier stop runs late.</div>
        `;
    },

    async renderCalendar(container) {
        const year = this.calDate.getFullYear();
        const monthIndex = this.calDate.getMonth();
        const events = await TFApi.get(`/api/calendar?year=${year}&month=${monthIndex + 1}`);

        const monthName = this.calDate.toLocaleDateString('en-US', { month: 'long', year: 'numeric' });
        const firstDay = new Date(year, monthIndex, 1).getDay();
        const daysInMonth = new Date(year, monthIndex + 1, 0).getDate();
        const totalCells = Math.ceil((firstDay + daysInMonth) / 7) * 7;

        const now = new Date();
        const eventsByDay = {};
        events.forEach(ev => {
            const d = Number(ev.dueDate.split('-')[2]);
            eventsByDay[d] = eventsByDay[d] || [];
            eventsByDay[d].push(ev);
        });

        let cellsHtml = '';
        for (let i = 0; i < totalCells; i++) {
            const dayNum = i - firstDay + 1;
            if (dayNum < 1 || dayNum > daysInMonth) {
                cellsHtml += '<div class="calendar-cell empty"></div>';
            } else {
                const isToday = now.getFullYear() === year && now.getMonth() === monthIndex && now.getDate() === dayNum;
                const dayEvents = eventsByDay[dayNum] || [];
                cellsHtml += `
                <div class="calendar-cell">
                    <span class="calendar-day-num ${isToday ? 'today' : ''}">${dayNum}</span>
                    ${dayEvents.map(ev => `
                        <button type="button" class="calendar-event-pill stage-${ev.stage}" data-cal-ev="${ev.taskId}">
                            ${TFApp.esc(ev.title)}
                        </button>
                    `).join('')}
                </div>`;
            }
        }

        container.innerHTML = `
            <div class="card">
                <div class="calendar-header">
                    <div class="card-title" style="font-size:18px;">${monthName}</div>
                    <div class="calendar-nav">
                        <button type="button" id="tf-cal-prev" class="btn-soft">Previous</button>
                        <button type="button" id="tf-cal-next" class="btn-soft">Next</button>
                    </div>
                </div>
                <div class="calendar-weekdays"><span>Sun</span><span>Mon</span><span>Tue</span><span>Wed</span><span>Thu</span><span>Fri</span><span>Sat</span></div>
                <div class="calendar-grid">${cellsHtml}</div>
            </div>
        `;

        document.getElementById('tf-cal-prev').onclick = () => { this.calDate = new Date(year, monthIndex - 1, 1); this.renderCalendar(container); };
        document.getElementById('tf-cal-next').onclick = () => { this.calDate = new Date(year, monthIndex + 1, 1); this.renderCalendar(container); };

        container.querySelectorAll('[data-cal-ev]').forEach(btn => {
            btn.onclick = () => {
                const ev = events.find(x => String(x.taskId) === btn.dataset.calEv);
                if (!ev) return;
                TFApp.openModal(ev.title, `
                    <div class="sub-list">
                        <div class="list-item-box"><span class="list-item-sub">Order</span><strong>${TFApp.esc(ev.orderName)}</strong></div>
                        <div class="list-item-box"><span class="list-item-sub">Stage</span><span class="stage-pill stage-${ev.stage}">${TFApp.esc(ev.stageLabel)}</span></div>
                        <div class="list-item-box"><span class="list-item-sub">Assignee</span><strong>${TFApp.esc(ev.assigneeName)}</strong></div>
                        <div class="list-item-box"><span class="list-item-sub">Due date</span><strong>${TFApp.formatShortDate(ev.dueDate)}</strong></div>
                        <div class="list-item-box"><span class="list-item-sub">Status</span>${TFAdminViews.statusBadge(ev.status, ev.statusLabel)}</div>
                    </div>
                    <div class="modal-actions"><button type="button" class="btn-primary" onclick="TFApp.closeModal()">Close</button></div>
                `);
            };
        });
    },

    async renderChats(container, searchQuery = '') {
        const threads = await TFApi.get('/api/chats/threads');
        const q = searchQuery.toLowerCase();
        const filteredThreads = threads.filter(t => !q || t.title.toLowerCase().includes(q) || (t.lastMessagePreview && t.lastMessagePreview.toLowerCase().includes(q)));

        if (!this.chatState.selectedThreadId || !filteredThreads.some(t => t.id === this.chatState.selectedThreadId)) {
            this.chatState.selectedThreadId = filteredThreads[0] ? filteredThreads[0].id : null;
        }
        const activeThread = filteredThreads.find(t => t.id === this.chatState.selectedThreadId) || null;
        const messages = activeThread ? await TFApi.get(`/api/chats/threads/${activeThread.id}/messages`) : [];

        container.innerHTML = `
            <div class="chat-layout">
                <div class="card">
                    <div class="card-header">
                        <div class="card-title">Messages</div>
                        <button type="button" id="tf-new-chat-btn" class="btn-soft" style="padding:4px 10px;font-size:12px;">+ New</button>
                    </div>
                    <div class="sub-list">
                        ${filteredThreads.length === 0 ? '<div class="empty-state">No conversations</div>' : filteredThreads.map(t => `
                            <button type="button" class="chat-thread-item ${activeThread && activeThread.id === t.id ? 'active' : ''}" data-thread-id="${t.id}">
                                <div class="list-item-left" style="min-width:0;">
                                    <span class="avatar-circle soft">${TFApp.esc(t.title.charAt(0).toUpperCase())}</span>
                                    <div style="min-width:0;">
                                        <div class="list-item-title">${TFApp.esc(t.title)}</div>
                                        <div class="list-item-sub" style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;max-width:155px;">${TFApp.esc(t.lastMessagePreview || t.subtitle || '')}</div>
                                    </div>
                                </div>
                                <span class="list-item-right">${TFApp.esc(t.relativeTime)}</span>
                            </button>
                        `).join('')}
                    </div>
                </div>

                <div class="card chat-pane">
                    ${activeThread ? `
                        <div class="card-header" style="padding-bottom:12px;border-bottom:1px solid var(--cloud-100);margin-bottom:0;">
                            <div class="list-item-left">
                                <span class="avatar-circle soft">${TFApp.esc(activeThread.title.charAt(0).toUpperCase())}</span>
                                <div>
                                    <div class="list-item-title">${TFApp.esc(activeThread.title)}</div>
                                    <div class="list-item-sub">${TFApp.esc(activeThread.subtitle || '')}</div>
                                </div>
                            </div>
                        </div>
                        <div id="tf-chat-box" class="chat-messages">
                            ${messages.map(m => `
                                <div class="msg-bubble ${m.mine ? 'mine' : 'theirs'}">
                                    ${!m.mine && activeThread.groupThread ? `<div style="font-size:11px;font-weight:700;margin-bottom:2px;color:var(--teal-700);">${TFApp.esc(m.senderName)}</div>` : ''}
                                    <div>${TFApp.esc(m.content)}</div>
                                </div>
                            `).join('')}
                        </div>
                        <form id="tf-chat-form" class="chat-compose">
                            <input id="tf-chat-input" class="form-input" placeholder="Type a message" autocomplete="off" required>
                            <button type="submit" class="btn-primary">Send</button>
                        </form>
                    ` : '<div class="empty-state">Select a conversation to start chatting.</div>'}
                </div>
            </div>
        `;

        const box = document.getElementById('tf-chat-box');
        if (box) box.scrollTop = box.scrollHeight;

        container.querySelectorAll('[data-thread-id]').forEach(btn => {
            btn.onclick = () => { this.chatState.selectedThreadId = Number(btn.dataset.threadId); this.renderChats(container, searchQuery); };
        });
        document.getElementById('tf-new-chat-btn').onclick = () => this.openNewChatModal(() => this.renderChats(container, searchQuery));

        const sendForm = document.getElementById('tf-chat-form');
        if (sendForm && activeThread) {
            sendForm.onsubmit = async (e) => {
                e.preventDefault();
                const input = document.getElementById('tf-chat-input');
                const content = input.value.trim();
                if (!content) return;
                input.value = '';
                await TFApi.post(`/api/chats/threads/${activeThread.id}/messages`, { content });
                this.renderChats(container, searchQuery);
            };
        }
    },

    openNewChatModal(onCreated) {
        TFApp.openModal('New conversation', `
            <form id="tf-new-chat-form">
                <div class="form-group"><label class="form-label">Conversation title</label><input id="nc-title" class="form-input" placeholder="e.g. Weaving floor" required></div>
                <div class="form-group"><label class="form-label">Subtitle / Role</label><input id="nc-sub" class="form-input" placeholder="e.g. Group, 3 people"></div>
                <label class="checkbox-row"><input id="nc-group" type="checkbox" checked><span>Group conversation</span></label>
                <div class="modal-actions">
                    <button type="button" class="btn-soft" onclick="TFApp.closeModal()">Cancel</button>
                    <button type="submit" class="btn-primary">Create</button>
                </div>
            </form>
        `);
        document.getElementById('tf-new-chat-form').onsubmit = async (e) => {
            e.preventDefault();
            const created = await TFApi.post('/api/chats/threads', {
                title: document.getElementById('nc-title').value.trim(),
                subtitle: document.getElementById('nc-sub').value.trim(),
                groupThread: document.getElementById('nc-group').checked
            });
            this.chatState.selectedThreadId = created.id;
            TFApp.closeModal();
            onCreated();
        };
    },

    async renderNotifications(container, searchQuery = '') {
        const url = this.notifFilter === 'ALL' ? '/api/notifications' : `/api/notifications?filter=${this.notifFilter}`;
        const list = await TFApi.get(url);
        const q = searchQuery.toLowerCase();
        const rows = list.filter(n => !q || n.message.toLowerCase().includes(q) || n.badgeLabel.toLowerCase().includes(q));

        const tabs = [
            { key: 'ALL', label: 'All' },
            { key: 'OVERDUE', label: 'Overdue' },
            { key: 'SHORTAGE', label: 'Shortage' },
            { key: 'UPDATES', label: 'Updates' }
        ];
        const badgeClass = (t) => ({ OVERDUE: 'badge-danger', SHORTAGE: 'badge-warn', TASK_DONE: 'badge-ok', UPDATE: 'badge-neutral' }[t] || 'badge-neutral');
        const iconFor = (t) => ({ OVERDUE: TFIcons.warning(), SHORTAGE: TFIcons.materials(), TASK_DONE: TFIcons.checkCircle(), UPDATE: TFIcons.tasks() }[t] || TFIcons.bell());

        container.innerHTML = `
            <div class="filter-toolbar">
                <div class="pill-bar">
                    ${tabs.map(t => `<button type="button" class="pill-tab ${this.notifFilter === t.key ? 'active' : ''}" data-notif-filter="${t.key}">${t.label}</button>`).join('')}
                </div>
                <button type="button" id="tf-mark-read-btn" class="btn-soft">Mark all read</button>
            </div>
            <div class="card">
                <div class="sub-list">
                    ${rows.length === 0 ? '<div class="empty-state">No notifications</div>' : rows.map(n => `
                        <div class="list-item-box" style="${n.readFlag ? 'opacity:0.75;' : ''}">
                            <div class="list-item-left">
                                <span class="avatar-circle soft">${iconFor(n.type)}</span>
                                <span class="badge-pill ${badgeClass(n.type)}">${TFApp.esc(n.badgeLabel)}</span>
                                <span class="list-item-title">${TFApp.esc(n.message)}</span>
                            </div>
                            <span class="list-item-right">${TFApp.esc(n.relativeTime)}</span>
                        </div>
                    `).join('')}
                </div>
            </div>
        `;

        container.querySelectorAll('[data-notif-filter]').forEach(btn => {
            btn.onclick = () => { this.notifFilter = btn.dataset.notifFilter; this.renderNotifications(container, searchQuery); };
        });
        document.getElementById('tf-mark-read-btn').onclick = async () => {
            await TFApi.post('/api/notifications/read-all', {});
            TFApp.refreshUnreadBadge();
            this.renderNotifications(container, searchQuery);
        };
    },

    async renderSettings(container) {
        const user = await TFApi.get('/api/auth/me');
        TFApp.user = user;

        container.innerHTML = `
            <div class="settings-grid">
                <div class="card">
                    <div class="card-header"><div class="card-title">Profile</div></div>
                    <form id="tf-sp-form">
                        <div class="form-group"><label class="form-label">Name</label><input id="sp-name" class="form-input" value="${TFApp.esc(user.name)}" required></div>
                        <div class="form-group"><label class="form-label">Email</label><input id="sp-email" type="email" class="form-input" value="${TFApp.esc(user.email)}" required></div>
                        <div class="form-group"><label class="form-label">Phone</label><input id="sp-phone" class="form-input" value="${TFApp.esc(user.phone || '')}"></div>
                        <button type="submit" class="btn-primary">Save profile</button>
                    </form>
                </div>

                <div class="settings-right-col">
                    <div class="card">
                        <div class="card-header"><div class="card-title">Change password</div></div>
                        <form id="tf-pw-form">
                            <div class="form-group"><label class="form-label">Current password</label><input id="sp-curr-pw" type="password" class="form-input" required></div>
                            <div class="form-group"><label class="form-label">New password</label><input id="sp-new-pw" type="password" class="form-input" minlength="6" required></div>
                            <button type="submit" class="btn-primary">Update password</button>
                        </form>
                    </div>

                    <div class="card">
                        <div class="card-header"><div class="card-title">Preferences</div></div>
                        <form id="tf-pref-form">
                            <label class="checkbox-row"><input id="pref-overdue" type="checkbox" ${user.alertOverdueTasks ? 'checked' : ''}><span>Alert me about overdue tasks</span></label>
                            <label class="checkbox-row"><input id="pref-shortages" type="checkbox" ${user.alertShortages ? 'checked' : ''}><span>Alert me about shortages</span></label>
                            <label class="checkbox-row"><input id="pref-summary" type="checkbox" ${user.sendDailySummary ? 'checked' : ''}><span>Send a daily summary</span></label>
                            ${user.admin ? `<div class="form-group" style="margin-top:12px;"><label class="form-label">Production goal target (m)</label><input id="pref-goal" type="number" min="100" class="form-input" value="${user.productionGoalTarget}"></div>` : ''}
                            <button type="submit" class="btn-soft" style="margin-top:10px;">Save preferences</button>
                        </form>
                    </div>
                </div>
            </div>
        `;

        document.getElementById('tf-sp-form').onsubmit = async (e) => {
            e.preventDefault();
            try {
                TFApp.user = await TFApi.put('/api/settings/profile', {
                    name: document.getElementById('sp-name').value.trim(),
                    email: document.getElementById('sp-email').value.trim(),
                    phone: document.getElementById('sp-phone').value.trim()
                });
                TFApp.toast('Profile saved');
                TFApp.renderShell();
            } catch (err) { TFApp.toast(err.message, true); }
        };
        document.getElementById('tf-pw-form').onsubmit = async (e) => {
            e.preventDefault();
            try {
                const res = await TFApi.put('/api/settings/password', {
                    currentPassword: document.getElementById('sp-curr-pw').value,
                    newPassword: document.getElementById('sp-new-pw').value
                });
                document.getElementById('tf-pw-form').reset();
                TFApp.toast(res.message);
            } catch (err) { TFApp.toast(err.message, true); }
        };
        document.getElementById('tf-pref-form').onsubmit = async (e) => {
            e.preventDefault();
            try {
                const goalInput = document.getElementById('pref-goal');
                TFApp.user = await TFApi.put('/api/settings/preferences', {
                    alertOverdueTasks: document.getElementById('pref-overdue').checked,
                    alertShortages: document.getElementById('pref-shortages').checked,
                    sendDailySummary: document.getElementById('pref-summary').checked,
                    productionGoalTarget: goalInput ? Number(goalInput.value) : null
                });
                TFApp.toast('Preferences saved');
            } catch (err) { TFApp.toast(err.message, true); }
        };
    },

    async renderMyTasks(container, searchQuery = '') {
        const allTasks = await TFApi.get('/api/my-tasks');
        const counts = {
            ALL: allTasks.length,
            NOT_STARTED: allTasks.filter(t => t.status === 'NOT_STARTED').length,
            IN_PROGRESS: allTasks.filter(t => t.status === 'IN_PROGRESS' || t.status === 'DELAYED').length,
            DONE: allTasks.filter(t => t.status === 'DONE').length
        };
        const overdueCount = allTasks.filter(t => t.overdue || t.status === 'DELAYED').length;

        const q = searchQuery.toLowerCase();
        const filtered = allTasks.filter(t => {
            const matchFilter = this.myTasksFilter === 'ALL'
                || (this.myTasksFilter === 'IN_PROGRESS' ? (t.status === 'IN_PROGRESS' || t.status === 'DELAYED') : t.status === this.myTasksFilter);
            return matchFilter && (!q || t.orderName.toLowerCase().includes(q) || t.stageLabel.toLowerCase().includes(q));
        });

        const tabs = [
            { key: 'ALL', label: `All tasks (${counts.ALL})` },
            { key: 'NOT_STARTED', label: `Not started (${counts.NOT_STARTED})` },
            { key: 'IN_PROGRESS', label: `In progress (${counts.IN_PROGRESS})` },
            { key: 'DONE', label: `Done (${counts.DONE})` }
        ];

        container.innerHTML = `
            <div class="filter-toolbar">
                <div class="pill-bar">
                    ${tabs.map(t => `<button type="button" class="pill-tab ${this.myTasksFilter === t.key ? 'active' : ''}" data-mt-filter="${t.key}">${t.label}</button>`).join('')}
                </div>
            </div>
            <div class="kpi-grid-4">
                <div class="kpi-card"><div class="kpi-value">${counts.ALL}</div><div class="kpi-label">${TFIcons.tasks()} My tasks</div></div>
                <div class="kpi-card"><div class="kpi-value">${counts.IN_PROGRESS}</div><div class="kpi-label">${TFIcons.orders()} In progress</div></div>
                <div class="kpi-card"><div class="kpi-value">${counts.DONE}</div><div class="kpi-label">${TFIcons.checkCircle()} Done</div></div>
                <div class="kpi-card"><div class="kpi-value">${overdueCount}</div><div class="kpi-label">${TFIcons.warning()} Overdue</div></div>
            </div>
            <div class="sub-list" style="gap:14px;">
                ${filtered.length === 0 ? `
                    <div class="card empty-state">
                        <div class="card-title" style="margin-bottom:6px;">No tasks assigned to you yet</div>
                        <p style="margin-bottom:14px;color:var(--slate-500);">Tasks assigned to your account by Admin will appear here. Meanwhile, you can explore live batches in Order Tracking or check the team Calendar.</p>
                        <div style="display:flex;gap:10px;justify-content:center;flex-wrap:wrap;">
                            <button type="button" class="btn-primary" onclick="TFApp.navigate('order-tracking')">View Order Tracking</button>
                            <button type="button" class="btn-soft" onclick="TFApp.navigate('dashboard')">View Dashboard</button>
                        </div>
                    </div>` : filtered.map(t => this.renderWorkerTaskCard(t)).join('')}
            </div>
        `;

        container.querySelectorAll('[data-mt-filter]').forEach(btn => {
            btn.onclick = () => { this.myTasksFilter = btn.dataset.mtFilter; this.renderMyTasks(container, searchQuery); };
        });
        filtered.forEach(t => this.bindWorkerTaskEvents(t, container, searchQuery));
    },

    renderWorkerTaskCard(t) {
        const r = 28, c = 2 * Math.PI * r, offset = c - (t.progressPercent / 100) * c;
        const ringColor = t.stage === 'DYEING' ? '#BE123C' : (t.stage === 'WEAVING' ? '#162B4D' : '#0D9488');
        const leftMeters = Math.max(0, t.targetMeters - t.completedMeters);

        const [y, m, d] = t.dueDate.split('-').map(Number);
        const dueLocal = new Date(y, m - 1, d);
        const todayLocal = new Date();
        todayLocal.setHours(0, 0, 0, 0);
        const daysLeft = Math.round((dueLocal - todayLocal) / 86400000);
        const dueText = daysLeft < 0 ? `Overdue (${TFApp.formatShortDate(t.dueDate)})`
            : `Due in ${daysLeft} day${daysLeft === 1 ? '' : 's'}, ${TFApp.formatShortDate(t.dueDate)}`;

        return `
        <div class="worker-task-card">
            <div class="worker-task-top">
                <div class="worker-task-left">
                    <svg width="72" height="72" viewBox="0 0 72 72">
                        <circle cx="36" cy="36" r="${r}" fill="none" stroke="#E2E8F0" stroke-width="7"/>
                        <circle cx="36" cy="36" r="${r}" fill="none" stroke="${ringColor}" stroke-width="7"
                            stroke-dasharray="${c.toFixed(1)}" stroke-dashoffset="${offset.toFixed(1)}"
                            stroke-linecap="round" transform="rotate(-90 36 36)"/>
                        <text x="36" y="40" text-anchor="middle" font-size="13.5" font-weight="700" fill="#0F1E36">${t.progressPercent}%</text>
                    </svg>
                    <div>
                        <div class="card-title" style="margin-bottom:5px;">${TFApp.esc(t.orderName)}</div>
                        <div style="margin-bottom:6px;"><span class="stage-pill stage-${t.stage}">${TFApp.esc(t.stageLabel)}</span></div>
                        <div style="font-size:13px;font-weight:600;color:var(--navy-900);">${t.completedMeters} of ${t.targetMeters} m done</div>
                        <div style="font-size:12.5px;font-weight:600;color:#B91C1C;">${leftMeters} m left</div>
                        <div class="list-item-sub">${dueText}</div>
                    </div>
                </div>
                ${TFAdminViews.statusBadge(t.status, t.statusLabel)}
            </div>
            <div class="worker-controls">
                <button type="button" class="step-btn" id="wt-dec-${t.id}">-</button>
                <input type="number" class="meter-input" id="wt-val-${t.id}" min="0" max="${t.targetMeters}" value="${t.completedMeters}">
                <button type="button" class="step-btn" id="wt-inc-${t.id}">+</button>
                <button type="button" class="quick-chip-btn" id="wt-half-${t.id}">Half</button>
                <button type="button" class="quick-chip-btn" id="wt-all-${t.id}">All</button>
                <button type="button" class="btn-navy" id="wt-save-${t.id}">Save update</button>
                <button type="button" class="btn-outline-teal" id="wt-done-${t.id}">Mark as done</button>
            </div>
        </div>`;
    },

    bindWorkerTaskEvents(t, container, searchQuery) {
        const input = document.getElementById(`wt-val-${t.id}`);
        if (!input) return;
        document.getElementById(`wt-dec-${t.id}`).onclick = () => { input.value = Math.max(0, Number(input.value || 0) - 5); };
        document.getElementById(`wt-inc-${t.id}`).onclick = () => { input.value = Math.min(t.targetMeters, Number(input.value || 0) + 5); };
        document.getElementById(`wt-half-${t.id}`).onclick = () => { input.value = Math.round(t.targetMeters / 2); };
        document.getElementById(`wt-all-${t.id}`).onclick = () => { input.value = t.targetMeters; };
        document.getElementById(`wt-save-${t.id}`).onclick = async () => {
            try {
                await TFApi.put(`/api/my-tasks/${t.id}/progress`, { completedMeters: Number(input.value || 0), markDone: false });
                TFApp.toast('Task progress saved');
                TFApp.refreshUnreadBadge();
                this.renderMyTasks(container, searchQuery);
            } catch (err) { TFApp.toast(err.message, true); }
        };
        document.getElementById(`wt-done-${t.id}`).onclick = async () => {
            try {
                await TFApi.put(`/api/my-tasks/${t.id}/progress`, { completedMeters: t.targetMeters, markDone: true });
                TFApp.toast('Task marked as done');
                TFApp.refreshUnreadBadge();
                this.renderMyTasks(container, searchQuery);
            } catch (err) { TFApp.toast(err.message, true); }
        };
    }
};
