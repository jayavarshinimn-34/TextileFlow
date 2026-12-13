window.TFAuthView = {
    mode: 'login',

    render(root, onAuthenticated) {
        const isLogin = this.mode === 'login';
        root.innerHTML = `
        <div class="auth-shell">
            <div class="auth-left">
                <div class="auth-left-inner">
                    <div class="segmented-toggle">
                        <button type="button" id="tf-tab-login" class="${isLogin ? 'active' : ''}">Log in</button>
                        <button type="button" id="tf-tab-signup" class="${!isLogin ? 'active' : ''}">Sign up</button>
                    </div>

                    ${isLogin ? this.loginHtml() : this.signupHtml()}

                    <div class="demo-login-bar">
                        <span class="demo-login-label">Quick demo access</span>
                        <div class="demo-pills">
                            <button type="button" class="demo-pill" data-demo-email="admin@example.com">Admin</button>
                            <button type="button" class="demo-pill" data-demo-email="meena@example.com">Meena (Dyer)</button>
                            <button type="button" class="demo-pill" data-demo-email="ravi@example.com">Ravi (Weaver)</button>
                        </div>
                    </div>
                </div>
            </div>

            <div class="auth-right">
                <div class="auth-showcase-frame">
                    ${TFIcons.loomLogo()}
                </div>
                <div class="auth-brand-title">TextileFlow</div>
                <div class="auth-brand-tagline">&ldquo;Every thread tells a story.&rdquo;</div>
                <div class="stage-pills-row">
                    <span class="stage-pill stage-YARN_SUPPLY">Yarn</span>
                    <span class="stage-pill stage-DYEING">Dyeing</span>
                    <span class="stage-pill stage-WEAVING">Weaving</span>
                    <span class="stage-pill stage-FINISHING">Finishing</span>
                    <span class="stage-pill stage-RETAIL">Retail</span>
                </div>
            </div>
        </div>`;

        document.getElementById('tf-tab-login').onclick = () => { this.mode = 'login'; this.render(root, onAuthenticated); };
        document.getElementById('tf-tab-signup').onclick = () => { this.mode = 'signup'; this.render(root, onAuthenticated); };

        document.querySelectorAll('[data-demo-email]').forEach(btn => {
            btn.onclick = async () => {
                try {
                    const user = await TFApi.post('/api/auth/login', { email: btn.dataset.demoEmail, password: 'password123' });
                    onAuthenticated(user);
                } catch (err) {
                    TFApp.toast(err.message, true);
                }
            };
        });

        if (isLogin) {
            document.getElementById('tf-login-form').onsubmit = async (e) => {
                e.preventDefault();
                try {
                    const user = await TFApi.post('/api/auth/login', {
                        email: document.getElementById('tf-login-email').value.trim(),
                        password: document.getElementById('tf-login-password').value
                    });
                    onAuthenticated(user);
                } catch (err) {
                    TFApp.toast(err.message, true);
                }
            };
            document.getElementById('tf-forgot-btn').onclick = () => this.openForgotModal();
        } else {
            document.getElementById('tf-signup-form').onsubmit = async (e) => {
                e.preventDefault();
                try {
                    const user = await TFApi.post('/api/auth/signup', {
                        name: document.getElementById('tf-su-name').value.trim(),
                        email: document.getElementById('tf-su-email').value.trim(),
                        phone: document.getElementById('tf-su-phone').value.trim(),
                        role: document.getElementById('tf-su-role').value,
                        password: document.getElementById('tf-su-pass').value
                    });
                    TFApp.toast('Account created! Welcome to TextileFlow.');
                    onAuthenticated(user);
                } catch (err) {
                    TFApp.toast(err.message, true);
                }
            };
        }
    },

    loginHtml() {
        return `
        <h1 class="auth-title">Welcome back</h1>
        <p class="auth-subtitle">Log in to see your orders and tasks.</p>
        <form id="tf-login-form">
            <div class="form-group">
                <label class="form-label" for="tf-login-email">Email</label>
                <input id="tf-login-email" class="form-input" type="email" placeholder="you@example.com" required>
            </div>
            <div class="form-group">
                <label class="form-label" for="tf-login-password">Password</label>
                <input id="tf-login-password" class="form-input" type="password" placeholder="Enter your password" required>
            </div>
            <div class="auth-forgot-row">
                <button type="button" id="tf-forgot-btn" class="link-btn">Forgot password?</button>
            </div>
            <button type="submit" class="btn-primary full-width">Log in</button>
        </form>
        <p class="auth-hint">New here? Sign up asks for your name, phone and role.</p>`;
    },

    signupHtml() {
        return `
        <h1 class="auth-title">Create account</h1>
        <p class="auth-subtitle">Sign up to join TextileFlow operations.</p>
        <form id="tf-signup-form">
            <div class="form-group">
                <label class="form-label" for="tf-su-name">Name</label>
                <input id="tf-su-name" class="form-input" type="text" placeholder="Your full name" required>
            </div>
            <div class="form-group">
                <label class="form-label" for="tf-su-email">Email</label>
                <input id="tf-su-email" class="form-input" type="email" placeholder="you@example.com" required>
            </div>
            <div class="form-group">
                <label class="form-label" for="tf-su-phone">Phone</label>
                <input id="tf-su-phone" class="form-input" type="text" placeholder="98XXX 00000" required>
            </div>
            <div class="form-group">
                <label class="form-label" for="tf-su-role">Role</label>
                <select id="tf-su-role" class="form-select">
                    <option value="WEAVER">Weaver</option>
                    <option value="DYER">Dyer</option>
                    <option value="SUPPLIER">Supplier</option>
                    <option value="GARMENT_UNIT">Garment unit</option>
                    <option value="RETAILER">Retailer</option>
                    <option value="ADMIN">Admin</option>
                </select>
            </div>
            <div class="form-group">
                <label class="form-label" for="tf-su-pass">Password</label>
                <input id="tf-su-pass" class="form-input" type="password" placeholder="At least 6 characters" minlength="6" required>
            </div>
            <button type="submit" class="btn-primary full-width">Sign up</button>
        </form>`;
    },

    openForgotModal() {
        TFApp.openModal('Reset password', `
            <form id="tf-fp-form">
                <div class="form-group">
                    <label class="form-label">Registered Email</label>
                    <input id="tf-fp-email" type="email" class="form-input" placeholder="you@example.com" required>
                </div>
                <div class="form-group">
                    <label class="form-label">New Password</label>
                    <input id="tf-fp-pass" type="password" class="form-input" minlength="6" placeholder="At least 6 characters" required>
                </div>
                <div class="modal-actions">
                    <button type="button" class="btn-soft" onclick="TFApp.closeModal()">Cancel</button>
                    <button type="submit" class="btn-primary">Update password</button>
                </div>
            </form>
        `);
        document.getElementById('tf-fp-form').onsubmit = async (e) => {
            e.preventDefault();
            try {
                const res = await TFApi.post('/api/auth/forgot-password', {
                    email: document.getElementById('tf-fp-email').value.trim(),
                    newPassword: document.getElementById('tf-fp-pass').value
                });
                TFApp.closeModal();
                TFApp.toast(res.message);
            } catch (err) {
                TFApp.toast(err.message, true);
            }
        };
    }
};
