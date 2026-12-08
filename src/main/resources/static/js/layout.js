// Shared header, inline SVG icons, mobile menu, and footer across InvoiceDesk pages

const SVG_ICONS = {
  mark: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M6 3h9l5 5v13H6z"/><path d="M15 3v5h5"/><path d="M9 13h6"/><path d="M9 17h4"/></svg>',
  dashboard: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="8" height="9" rx="1"/><rect x="13" y="3" width="8" height="5" rx="1"/><rect x="13" y="10" width="8" height="11" rx="1"/><rect x="3" y="14" width="8" height="7" rx="1"/></svg>',
  clients: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>',
  invoices: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M14 2H6a2 2 0 0 0-2 2v16l3-2 3 2 3-2 3 2 3-2V8z"/><path d="M14 2v6h6"/><path d="M8 12h8"/><path d="M8 16h5"/></svg>',
  settings: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9c.26.6.79 1 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>',
  plus: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 5v14"/><path d="M5 12h14"/></svg>',
  menu: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M4 7h16"/><path d="M4 12h16"/><path d="M4 17h16"/></svg>',
  download: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><path d="M7 10l5 5 5-5"/><path d="M12 15V3"/></svg>',
  mail: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="5" width="18" height="14" rx="2"/><path d="M3 7l9 6 9-6"/></svg>',
  logout: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="M16 17l5-5-5-5"/><path d="M21 12H9"/></svg>'
};

function renderAppShell(activeKey) {
  const headerEl = document.getElementById("app-header");
  const footerEl = document.getElementById("app-footer");
  const user = TokenStore.getUser();
  const isLoggedIn = Boolean(TokenStore.getToken());

  if (headerEl) {
    if (isLoggedIn) {
      headerEl.innerHTML = `
        <header class="topbar">
          <div class="topbar-inner">
            <a href="/dashboard.html" class="brand">
              <span class="brand-mark">${SVG_ICONS.mark}</span>
              <span>InvoiceDesk</span>
            </a>
            <nav class="nav-links" id="nav-links">
              <a href="/dashboard.html" class="nav-link ${activeKey === 'dashboard' ? 'active' : ''}">${SVG_ICONS.dashboard} Dashboard</a>
              <a href="/clients.html" class="nav-link ${activeKey === 'clients' ? 'active' : ''}">${SVG_ICONS.clients} Clients</a>
              <a href="/invoices.html" class="nav-link ${activeKey === 'invoices' ? 'active' : ''}">${SVG_ICONS.invoices} Invoices</a>
              <a href="/invoice-builder.html" class="nav-link ${activeKey === 'builder' ? 'active' : ''}">${SVG_ICONS.plus} New Invoice</a>
              <a href="/settings.html" class="nav-link ${activeKey === 'settings' ? 'active' : ''}">${SVG_ICONS.settings} Settings</a>
            </nav>
            <div class="nav-actions">
              <span class="field-hint" style="display:inline-block;">${escapeHtml(user ? user.businessName : '')}</span>
              <button type="button" class="btn btn-secondary btn-sm" id="logout-btn">${SVG_ICONS.logout} Sign out</button>
              <button type="button" class="mobile-menu-btn" id="mobile-menu-btn" aria-label="Toggle menu">${SVG_ICONS.menu}</button>
            </div>
          </div>
        </header>
      `;

      document.getElementById("logout-btn").addEventListener("click", () => {
        TokenStore.clear();
        window.location.href = "/login.html";
      });
    } else {
      headerEl.innerHTML = `
        <header class="topbar">
          <div class="topbar-inner">
            <a href="/index.html" class="brand">
              <span class="brand-mark">${SVG_ICONS.mark}</span>
              <span>InvoiceDesk</span>
            </a>
            <div class="nav-actions">
              <a href="/login.html" class="btn btn-secondary btn-sm">Sign in</a>
              <a href="/register.html" class="btn btn-primary btn-sm">Create account</a>
            </div>
          </div>
        </header>
      `;
    }

    const menuBtn = document.getElementById("mobile-menu-btn");
    const navLinks = document.getElementById("nav-links");
    if (menuBtn && navLinks) {
      menuBtn.addEventListener("click", () => {
        navLinks.classList.toggle("open");
      });
    }
  }

  if (footerEl) {
    footerEl.innerHTML = `
      <footer class="site-footer">
        <div class="footer-inner">
          <span>InvoiceDesk: GST invoicing and payment follow-ups for independent professionals.</span>
          <div class="footer-links">
            <a href="/terms.html">Terms of Service</a>
            <a href="/privacy.html">Privacy Policy</a>
          </div>
        </div>
      </footer>
    `;
  }
}
