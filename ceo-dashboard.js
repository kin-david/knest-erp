// =====================================================================
// Boiete D'Arte – Admin (CEO / Administrator)
// Frontend only. All figures are SAMPLE data until the Java (Spring Boot)
// REST API + MySQL backend is connected.
// =====================================================================

const WEBSITE_URL = 'landing-page.html';   // TODO: address of the public Box or Art website
const CURRENCY = 'KES';    // TODO: confirm the business currency

// ---------- Icons (simple inline SVG paths) ----------
const svg = (d) =>
  `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">${d}</svg>`;

const ICONS = {
  home: svg('<path d="M3 11l9-8 9 8"/><path d="M5 10v10h14V10"/>'),
  dashboard: svg('<rect x="3" y="3" width="7" height="9"/><rect x="14" y="3" width="7" height="5"/><rect x="14" y="12" width="7" height="9"/><rect x="3" y="16" width="7" height="5"/>'),
  shop: svg('<path d="M6 2L3 6v14h18V6l-3-4z"/><path d="M3 6h18"/><path d="M16 10a4 4 0 0 1-8 0"/>'),
  brands: svg('<path d="M20 12l-8 8-9-9V3h8z"/><circle cx="7.5" cy="7.5" r="1.5"/>'),
  apps: svg('<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/>'),
  messaging: svg('<path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>'),
  services: svg('<path d="M14.7 6.3a4 4 0 0 0-5.4 5.4L3 18l3 3 6.3-6.3a4 4 0 0 0 5.4-5.4l-2.5 2.5-2.4-.6-.6-2.4z"/>'),
  departments: svg('<circle cx="9" cy="8" r="3"/><path d="M3 20a6 6 0 0 1 12 0"/><circle cx="17" cy="9" r="2.5"/><path d="M16 14a5 5 0 0 1 6 5"/>'),
  about: svg('<circle cx="12" cy="12" r="9"/><path d="M12 11v6"/><path d="M12 7.5v.01"/>'),
  contact: svg('<rect x="3" y="5" width="18" height="14" rx="2"/><path d="M3 7l9 6 9-6"/>'),
  reports: svg('<path d="M4 20V10"/><path d="M10 20V4"/><path d="M16 20v-7"/><path d="M22 20H2"/>'),
  settings: svg('<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1-1.5 1.7 1.7 0 0 0-1.9.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.9 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1 1.7 1.7 0 0 0-.3-1.9l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.9.3h0a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5h0a1.7 1.7 0 0 0 1.9-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.9v0a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/>'),
  access: svg('<rect x="4" y="11" width="16" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/>'),
  search: svg('<circle cx="11" cy="11" r="7"/><path d="M21 21l-4.3-4.3"/>'),
  bell: svg('<path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/>'),
  list: svg('<path d="M9 6h12M9 12h12M9 18h12"/><path d="M3.5 6h.01M3.5 12h.01M3.5 18h.01"/>'),
  add: svg('<path d="M12 5v14M5 12h14"/>'),
  minus: svg('<path d="M5 12h14"/>'),
  pin: svg('<path d="M12 17v5"/><path d="M9 3h6l-1 7 3 3H7l3-3z"/>'),
  folder: svg('<path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/>'),
  code: svg('<path d="M8 8l-4 4 4 4M16 8l4 4-4 4"/>'),
  megaphone: svg('<path d="M3 11v2a1 1 0 0 0 1 1h3l8 4V6L7 10H4a1 1 0 0 0-1 1z"/><path d="M18 9a4 4 0 0 1 0 6"/>'),
  palette: svg('<path d="M12 3a9 9 0 0 0 0 18c1.1 0 2-.9 2-2 0-.6-.2-1-.5-1.4-.3-.4-.5-.8-.5-1.3 0-1.1.9-2 2-2h2.3A3.7 3.7 0 0 0 21 10.6C21 6.4 17 3 12 3z"/><path d="M7.5 11h.01M10 7.5h.01M14.5 7.5h.01"/>'),
  account: svg('<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>'),
  panel: svg('<rect x="3" y="4" width="18" height="16" rx="3"/><path d="M9 4v16"/>'),
  chevR: svg('<path d="M9 6l6 6-6 6"/>'),
  arrowUp: svg('<path d="M12 19V5M6 11l6-6 6 6"/>'),
  arrowDown: svg('<path d="M12 5v14M6 13l6 6 6-6"/>'),
  info: svg('<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 7.5v.01"/>'),
  external: svg('<path d="M14 4h6v6M20 4l-9 9"/><path d="M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"/>'),
  globe: svg('<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/>'),
  sync: svg('<path d="M20 11a8 8 0 0 0-14-4M4 5v4h4"/><path d="M4 13a8 8 0 0 0 14 4M20 19v-4h-4"/>'),
  sparkle: svg('<path d="M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z"/>'),
};

// ---------- Brand logo: always the original image files in /assets ----------
// Add your files to assets/ as logo.svg|png (full BA. BOX OR ART logo)
// and monogram.svg|png (the BA. monogram alone). The code never draws or retypes the logo.
const LOGO_SOURCES = {
  full: { files: ['assets/logo.svg', 'assets/logo.png'], alt: 'BA. BOX OR ART', hint: 'assets/logo.svg' },
  mono: { files: ['assets/monogram.svg', 'assets/monogram.png'], alt: 'BA.', hint: 'assets/monogram.svg' },
};

function logoEl(kind) {
  const cfg = LOGO_SOURCES[kind];
  const wrap = document.createElement('div');
  wrap.className = `logo-plate logo-${kind}`;
  const img = new Image();
  img.alt = cfg.alt;
  let i = 0;
  img.onerror = () => {
    i += 1;
    if (i < cfg.files.length) {
      img.src = cfg.files[i];
    } else {
      // Logo file not added yet: show a plain note, never a recreated logo
      wrap.classList.add('missing');
      wrap.textContent = kind === 'full' ? `Add ${cfg.hint}` : 'Add monogram';
    }
  };
  img.src = cfg.files[0];
  wrap.appendChild(img);
  return wrap;
}

// ---------- Navigation (order from the spec) ----------
const NAV_ITEMS = [
  { id: 'home',        label: 'Home',           icon: 'home' },
  { id: 'dashboard',   label: 'Dashboard',      icon: 'dashboard' },
  { id: 'shop',        label: 'Shop',           icon: 'shop' },
  { id: 'brands',      label: 'Our Brands',     icon: 'brands' },
  { id: 'apps',        label: 'Applications',   icon: 'apps' },
  { id: 'messaging',   label: 'Messaging',      icon: 'messaging' },
  { id: 'services',    label: 'Services',       icon: 'services' },
  { id: 'departments', label: 'Departments',    icon: 'departments' },
  { id: 'about',       label: 'About Us',       icon: 'about' },
  { id: 'contact',     label: 'Contact Us',     icon: 'contact' },
  { id: 'reports',     label: 'Reports',        icon: 'reports' },
  { id: 'settings',    label: 'Settings',       icon: 'settings' },
  { id: 'access',      label: 'Access Control', icon: 'access' },
];

// Sidebar groups (same 13 items, same order)
const SIDEBAR_GROUPS = [
  ['Platform', ['home', 'dashboard', 'shop', 'brands', 'apps', 'messaging', 'services', 'departments']],
  ['Website',  ['about', 'contact']],
  ['System',   ['reports', 'settings', 'access']],
];

const SECTION_INFO = {
  home: 'Navigation landing page.',
  shop: 'Manage products, orders and commercial activities shown on the public website.',
  brands: "Manage brands under Boiete D'Arte: information, identity and associated activities.",
  apps: 'Manage software applications developed or distributed by the company, including info and downloads.',
  messaging: "Inbox for messages from the website's users. Only the Marketing team and the CEO Office can reply; everyone else can read.",
  services: 'Manage the services offered: descriptions and availability.',
  departments: 'Organisational structure: departments, staff, activities, responsibilities and schedules.',
  about: "Manage the company's public information shown on the website.",
  contact: 'Manage contact details and customer communication information.',
  reports: 'Business, departmental, financial and operational reports, plus the audit log.',
  settings: 'System configuration.',
  access: 'User roles, permissions and access restrictions.',
};

const NAV_BADGES = { messaging: 3 };

// Home menu: items with sub-items get a +/- toggle and open on a vertical rail
const NAV_CHILDREN = {
  shop: [['products', 'Products'], ['orders', 'Orders'], ['commercial', 'Commercial']],
  reports: [['business', 'Business'], ['departmental', 'Departmental'], ['financial', 'Financial'], ['operational', 'Operational']],
};

// Home menu, right pane: [label, icon, section to open]
const PANE = {
  top: [['Notifications', 'bell', 'messaging'], ['Activity log', 'list', 'reports']],
  groups: [
    { title: 'Services', icon: 'pin', items: [
      ['Digital Marketing', 'megaphone', 'services'], ['Development', 'code', 'services'],
      ['Graphic Design', 'palette', 'services'], ['Account Management', 'account', 'services'] ] },
    { title: 'Departments', icon: 'folder', items: [
      ['Digital Marketing', 'megaphone', 'departments'], ['Development', 'code', 'departments'],
      ['Graphic Design', 'palette', 'departments'], ['Account Management', 'account', 'departments'] ] },
  ],
};

// ---------- SAMPLE DATA (design preview only) ----------
// TODO (backend): replace every value below with data from the Java REST API / MySQL.
const SAMPLE = {
  kpis: [
    // Revenue is computed from the chart series below
    { label: 'Active Projects',      value: '11', pct: 18,  up: true,  good: true,  sub: ['+2', 'vs last week'] },
    { label: 'Enquiry Conversion',   value: '24%', pct: 2.0, up: true,  good: true,  sub: ['+3', 'vs last week'] },
    { label: 'Overdue Projects',     value: '4',  pct: 25,  up: true,  good: false, sub: ['+1', 'vs last week'] },
  ],
  enq: {
    status:   [['New', 9], ['In Progress', 5], ['Quote sent', 2], ['Converted', 1]],
    sources:  [['Website form', 8], ['Shop', 4], ['Referral', 3], ['Social media', 2]],
    services: [['Development', 6], ['Digital Marketing', 5], ['Graphic Design', 4], ['Account Management', 2]],
  },
  retention: {
    series: [['Enterprises', '#e6e6ea', [78, 84, 81, 90, 86, 95]], ['SMEs', '#8d8d96', [42, 55, 48, 60, 52, 68]], ['Startups', '#55555c', [60, 38, 66, 45, 70, 58]]],
  },
  depts: [
    { name: 'Development',        icon: 'code',      projects: 12, progress: 68, status: 'On track' },
    { name: 'Digital Marketing',  icon: 'megaphone', projects: 9,  progress: 45, status: 'At risk' },
    { name: 'Graphic Design',     icon: 'palette',   projects: 8,  progress: 80, status: 'On track' },
    { name: 'Account Management', icon: 'account',   projects: 7,  progress: 55, status: 'On track' },
  ],
  inbox: [
    { from: 'Website visitor', subject: 'Website development quote request', src: 'Contact form', time: '12 min ago', owner: 'Marketing', unread: true },
    { from: 'Shop customer',   subject: 'Question about an order delivery',  src: 'Shop',         time: '1 h ago',    owner: 'Marketing', unread: true },
    { from: 'Brand partner',   subject: 'Partnership and collaboration proposal', src: 'Contact form', time: '3 h ago', owner: 'CEO Office', unread: true },
    { from: 'App user',        subject: 'Feedback on a downloaded application', src: 'Downloads',  time: 'Yesterday',  owner: 'Marketing', unread: false },
  ],
  attention: [
    ['3 enquiries awaiting reply', 'messaging'],
    ['4 overdue projects', 'departments'],
    ['2 orders to confirm', 'shop'],
  ],
};

// ---------- State ----------
let current = 'home';
let currentChild = null;
let rightSel = null;
let sidebarCollapsed = false;
let syncMsg = 'Live · synced 2 min ago';
let redrawRevenue = null;
const openSet = new Set();

const $ = (sel) => document.querySelector(sel);
const el = (tag, cls, html) => {
  const e = document.createElement(tag);
  if (cls) e.className = cls;
  if (html != null) e.innerHTML = html;
  return e;
};

// =====================================================================
// HOME landing: collapsed pill + two-pane menu (black glass, purple selected)
// =====================================================================
function buildRail() {
  const rail = el('nav', 'rail');
  rail.setAttribute('aria-label', 'Main navigation');

  const logo = el('div', 'rail-logo');
  logo.appendChild(logoEl('mono')); // BA. monogram only
  rail.appendChild(logo);

  const items = el('div', 'rail-items');
  const SPLIT = 10; // Reports, Settings and Access Control sit below the connector line
  const make = (item) => {
    const b = el('button', 'rail-btn' + (item.id === current ? ' active' : ''), ICONS[item.icon]);
    b.title = item.label;
    b.setAttribute('aria-label', item.label);
    if (NAV_BADGES[item.id]) b.appendChild(el('span', 'rail-badge', NAV_BADGES[item.id]));
    b.addEventListener('click', () => go(item.id));
    return b;
  };
  NAV_ITEMS.slice(0, SPLIT).forEach((i) => items.appendChild(make(i)));
  items.appendChild(el('div', 'rail-line'));
  NAV_ITEMS.slice(SPLIT).forEach((i) => items.appendChild(make(i)));
  rail.appendChild(items);
  return rail;
}

function buildPane() {
  const pane = el('div', 'menu-right');
  const link = ([label, icon, to], key) => {
    const b = el('button', 'pane-item' + (rightSel === key ? ' sel' : ''), ICONS[icon] + `<span>${label}</span>`);
    b.addEventListener('click', () => { rightSel = key; go(to); });
    return b;
  };
  PANE.top.forEach((t) => pane.appendChild(link(t, 'top:' + t[0])));
  PANE.groups.forEach((g) => {
    const grp = el('div', 'pane-group');
    grp.appendChild(el('div', 'pane-title', `<span>${g.title} (${g.items.length})</span>${ICONS[g.icon]}`));
    g.items.forEach((i) => grp.appendChild(link(i, g.title + ':' + i[0])));
    pane.appendChild(grp);
  });
  return pane;
}

function buildMenu(host) {
  host.innerHTML = '';
  const menu = el('div', 'menu');
  const left = el('div', 'menu-left');

  // Logo at the top (original image file), search below it
  const head = el('div', 'menu-head');
  const logoWrap = el('div', 'menu-logo');
  logoWrap.appendChild(logoEl('full'));
  head.appendChild(logoWrap);
  left.appendChild(head);
  left.insertAdjacentHTML('beforeend',
    `<label class="menu-search">${ICONS.search}<input type="text" placeholder="Search sections..."></label>`);

  const list = el('div', 'menu-list');
  NAV_ITEMS.forEach((item) => {
    const kids = NAV_CHILDREN[item.id];
    const open = !!kids && openSet.has(item.id);
    const group = el('div', 'menu-group');
    group.dataset.label = item.label.toLowerCase();

    let right = '';
    if (kids) right = `<span class="mi-toggle" data-toggle>${open ? ICONS.minus : ICONS.add}</span>`;
    else if (NAV_BADGES[item.id]) right = `<span class="mi-badge">${NAV_BADGES[item.id]}</span>`;

    const b = el('button', 'menu-item' + (item.id === current ? ' active' : ''),
      `${ICONS[item.icon]}<span class="mi-label">${item.label}</span>${right}`);
    b.addEventListener('click', (e) => {
      if (e.target.closest('[data-toggle]')) {
        e.stopPropagation();
        if (openSet.has(item.id)) openSet.delete(item.id); else openSet.add(item.id);
        buildMenu(host);
        return;
      }
      go(item.id);
    });
    group.appendChild(b);

    if (open) {
      const subs = el('div', 'subs');
      kids.forEach(([key, label]) => {
        const s = el('button', 'sub-item' + (item.id === current && currentChild === key ? ' sel' : ''),
          `${ICONS.folder}<span>${label}</span>`);
        s.addEventListener('click', () => go(item.id, key));
        subs.appendChild(s);
      });
      group.appendChild(subs);
    }
    list.appendChild(group);
  });
  left.appendChild(list);

  left.querySelector('.menu-search input').addEventListener('input', (e) => {
    const q = e.target.value.trim().toLowerCase();
    list.querySelectorAll('.menu-group').forEach((g) => g.classList.toggle('hidden', !!q && !g.dataset.label.includes(q)));
  });

  menu.appendChild(left);
  menu.appendChild(buildPane());
  host.appendChild(menu);
}

function renderLanding() {
  const wrap = $('#landing-navs');
  wrap.innerHTML = '';
  wrap.appendChild(buildRail());
  const host = el('div', 'menu-host');
  wrap.appendChild(host);
  buildMenu(host);
}

// =====================================================================
// WORKSPACE: dark sidebar (Platform / Website / System)
// =====================================================================
function renderSidebar() {
  const sb = $('#sidebar');
  $('#shell').classList.toggle('collapsed', sidebarCollapsed);

  const item = (id) => {
    const it = NAV_ITEMS.find((i) => i.id === id);
    let extra = '';
    if (id === 'settings') extra = `<span class="sb-chev">${ICONS.chevR}</span>`;
    else if (NAV_BADGES[id]) extra = `<span class="sb-badge">${NAV_BADGES[id]}</span>`;
    return `<button class="sb-item${id === current ? ' active' : ''}" data-id="${id}" title="${it.label}">${ICONS[it.icon]}<span class="sb-label">${it.label}</span>${extra}</button>`;
  };

  sb.innerHTML = `
    <div class="sb-top"><div class="sb-logo"></div>
      <button class="sb-toggle" title="${sidebarCollapsed ? 'Expand' : 'Collapse'} menu">${ICONS.panel}</button></div>
    <label class="sb-search">${ICONS.search}<input type="text" id="sb-q" placeholder="Search..."><kbd>Ctrl K</kbd></label>
    <div class="sb-scroll">
      ${SIDEBAR_GROUPS.map(([title, ids]) =>
        `<div class="sb-group"><div class="sb-group-title">${title}</div>${ids.map(item).join('')}</div>`).join('')}
    </div>
    <div class="sb-bottom">
      <div class="sb-attn">
        <div class="sb-attn-title">${ICONS.sparkle}<span>Needs your attention</span></div>
        <ul>${SAMPLE.attention.map(([t, to]) => `<li><button data-go="${to}">${t}</button></li>`).join('')}</ul>
      </div>
      <div class="sb-links">
        <a class="sb-link" href="${WEBSITE_URL}" target="_blank" rel="noopener">${ICONS.globe}<span class="sb-label">Public website</span></a>
        <button class="sb-link" data-go="reports">${ICONS.list}<span class="sb-label">Audit log</span></button>
      </div>
      <div class="sb-sync">
        <span class="sync-dot"></span>
        <div class="sync-text"><b>Website sync</b><small id="sync-msg">${syncMsg}</small></div>
        <button class="sb-sync-btn" id="sync-btn" title="Sync now">${ICONS.sync}</button>
      </div>
    </div>`;

  sb.querySelector('.sb-logo').appendChild(logoEl(sidebarCollapsed ? 'mono' : 'full'));

  sb.querySelectorAll('.sb-item').forEach((b) => b.addEventListener('click', () => go(b.dataset.id)));
  sb.querySelectorAll('[data-go]').forEach((b) => b.addEventListener('click', () => go(b.dataset.go)));
  sb.querySelector('.sb-toggle').addEventListener('click', toggleSidebar);

  // Search filters the sections
  sb.querySelector('#sb-q').addEventListener('input', (e) => {
    const q = e.target.value.trim().toLowerCase();
    sb.querySelectorAll('.sb-group').forEach((g) => {
      let any = false;
      g.querySelectorAll('.sb-item').forEach((b) => {
        const hit = !q || b.title.toLowerCase().includes(q);
        b.classList.toggle('hidden', !hit);
        if (hit) any = true;
      });
      g.classList.toggle('hidden', !any);
    });
  });

  // Simulated website sync
  const btn = sb.querySelector('#sync-btn');
  btn.addEventListener('click', () => {
    const msg = sb.querySelector('#sync-msg');
    btn.classList.add('spin');
    msg.textContent = 'Syncing…';
    setTimeout(() => {
      btn.classList.remove('spin');
      syncMsg = 'Live · synced just now';
      msg.textContent = syncMsg;
    }, 1200);
  });
}

function toggleSidebar() {
  sidebarCollapsed = !sidebarCollapsed;
  renderSidebar();
  setTimeout(() => redrawRevenue && redrawRevenue(), 230);
}

// =====================================================================
// CEO dashboard
// =====================================================================
const rng = (seed) => () => {
  seed |= 0; seed = (seed + 0x6D2B79F5) | 0;
  let t = Math.imul(seed ^ (seed >>> 15), 1 | seed);
  t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
  return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
};
const sum = (a) => a.reduce((x, y) => x + y, 0);

function revenueSeries(n, seed) {
  const r = rng(seed);
  return Array.from({ length: n }, (_, i) =>
    Math.max(12000, Math.round((34000 + 9000 * Math.sin(i / 4.2) + (r() - 0.5) * 9000 + i * (1200 / n)) / 10) * 10));
}
function revenueStats(range) {
  const data = revenueSeries(range, 7);
  const prev = revenueSeries(range, 13);
  return { data, total: sum(data), pct: ((sum(data) - sum(prev)) / sum(prev)) * 100 };
}
function niceScale(maxV) {
  for (const step of [5000, 10000, 20000, 25000, 50000, 100000]) {
    const max = Math.ceil(maxV / step) * step;
    if (max / step <= 4) return { max, step };
  }
  return { max: Math.ceil(maxV / 100000) * 100000, step: 100000 };
}

const deltaIco = (up, good) =>
  `<span class="dot-ico ${good ? 'good' : 'bad'}">${up ? ICONS.arrowUp : ICONS.arrowDown}</span>`;

function renderDashboard(c) {
  const rev = revenueStats(30);
  const kpis = [
    { label: 'Revenue (30 days)', value: `${CURRENCY} ${(rev.total / 1e6).toFixed(2)}M`, pct: Math.abs(rev.pct), up: rev.pct >= 0, good: rev.pct >= 0, sub: ['', 'vs previous 30 days'] },
    ...SAMPLE.kpis,
  ];
  const kpiHtml = kpis.map((k) => `
    <div class="card">
      <div class="kpi-top"><span>${k.label}</span>
        <span class="kpi-delta ${k.good ? 'g' : 'r'}">${deltaIco(k.up, k.good)}${k.pct.toFixed(1)}%</span></div>
      <div class="kpi-val">${k.value}</div>
      <div class="kpi-sub">${k.sub[0] ? `<b class="${k.good ? 'g' : 'r'}">${k.sub[0]}</b> ` : ''}${k.sub[1]}</div>
    </div>`).join('');

  const months = Array.from({ length: 6 }, (_, i) => {
    const d = new Date(); d.setMonth(d.getMonth() - (5 - i));
    return d.toLocaleString('en-US', { month: 'short' });
  });
  const legend = SAMPLE.retention.series.map(([n, col]) => `<span><i style="background:${col}"></i>${n}</span>`).join('');
  const gbars = months.map((m, mi) => `
    <div class="gcol"><div class="bars">${SAMPLE.retention.series.map(([n, col, vals]) =>
      `<i style="height:${vals[mi]}%;background:${col}" title="${n}: ${vals[mi]}%"></i>`).join('')}</div><small>${m}</small></div>`).join('');

  const depts = SAMPLE.depts.map((d) => `
    <div class="drow">
      <div class="dname"><span class="badge">${ICONS[d.icon]}</span>${d.name}</div>
      <div>${d.projects}</div>
      <div class="meter"><div><i style="width:${d.progress}%"></i></div><span>${d.progress}%</span></div>
      <div><span class="status ${d.status === 'On track' ? 'ok' : 'risk'}">${d.status}</span></div>
    </div>`).join('');

  const inbox = SAMPLE.inbox.map((m) => `
    <div class="msg">
      <span class="unread${m.unread ? '' : ' read'}"></span>
      <div class="msg-body"><b>${m.subject}</b><small>${m.from} · ${m.src} · ${m.time}</small></div>
      <span class="tag ${m.owner === 'CEO Office' ? 'ceo' : 'mk'}">${m.owner}</span>
    </div>`).join('');

  c.innerHTML = `
    <div class="kpis">${kpiHtml}</div>

    <div class="card">
      <div class="card-top">
        <div><div class="card-label">Revenue over time ${ICONS.info}</div><div class="big" id="rev-total"></div></div>
        <div class="rev-right">
          <span class="delta-inline" id="rev-delta"></span>
          <div class="seg" id="rev-range"><button data-r="7">7D</button><button data-r="30" class="on">30D</button><button data-r="90">90D</button></div>
        </div>
      </div>
      <div class="chart-wrap" id="rev-chart"></div>
      <div class="xlabels" id="rev-x"></div>
    </div>

    <div class="row-a">
      <div class="card">
        <div class="card-label">Enquiries Management</div>
        <div class="tabs" id="enq-tabs">
          <button data-t="status" class="on">Status</button><button data-t="sources">Sources</button><button data-t="services">Services</button>
        </div>
        <div class="segbars" id="enq-seg"></div>
        <div class="sboxes" id="enq-boxes"></div>
      </div>

      <div class="card">
        <div class="card-top"><div class="card-label">Client Retention</div><span class="chip-mini">Last 6 months</span></div>
        <div class="big">95% <small class="g">12% <span>vs last month</span></small></div>
        <div class="legend">${legend}</div>
        <div class="gbars">${gbars}</div>
      </div>
    </div>

    <div class="row-b">
      <div class="card">
        <div class="card-label">Department Performance</div>
        <div class="drow head"><span>Department</span><span>Projects</span><span>Progress</span><span>Status</span></div>
        ${depts}
      </div>

      <div class="card">
        <div class="card-top">
          <div class="card-label">Website Inbox</div>
          <button class="btn-ghost" data-go="messaging">${ICONS.messaging}Open Messaging</button>
        </div>
        <div style="margin-top:8px">${inbox}</div>
        <p class="inbox-foot">Messages from the website's users. Only the Marketing team and the CEO Office can reply.</p>
      </div>
    </div>
    <p class="note">Sample figures for the design preview. They will be loaded from MySQL through the REST API.</p>`;

  c.querySelectorAll('[data-go]').forEach((b) => b.addEventListener('click', () => go(b.dataset.go)));
  mountRevenue(c);
  mountEnquiries(c);
}

// ---------- Revenue chart (SVG, crosshair + tooltip + date pill) ----------
function mountRevenue(c) {
  const wrap = c.querySelector('#rev-chart');
  const xl = c.querySelector('#rev-x');
  const totalEl = c.querySelector('#rev-total');
  const deltaEl = c.querySelector('#rev-delta');
  const H = 250, PL = 46, PR = 14, PT = 16, PB = 8;
  const fmtD = new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric' });
  const fmtL = new Intl.DateTimeFormat('en-US', { weekday: 'short', month: 'short', day: 'numeric' });
  let data = [], dates = [], hover = 0, geo = null;

  function load(range) {
    const st = revenueStats(range);
    data = st.data;
    const now = new Date();
    dates = data.map((_, i) => new Date(now.getFullYear(), now.getMonth(), now.getDate() - (range - 1 - i)));
    totalEl.textContent = `${CURRENCY} ${st.total.toLocaleString('en-US')}`;
    const up = st.pct >= 0;
    deltaEl.innerHTML = `${deltaIco(up, up)}<b class="${up ? 'g' : 'r'}">${Math.abs(st.pct).toFixed(1)}%</b> vs previous ${range} days`;
    hover = Math.round((range - 1) * 0.3);
    draw();
  }

  function draw() {
    const W = wrap.clientWidth;
    if (!W) return;
    const n = data.length;
    const { max, step } = niceScale(Math.max(...data));
    const iw = W - PL - PR, ih = H - PT - PB;
    const X = (i) => PL + (i / (n - 1)) * iw;
    const Y = (v) => PT + ih - (v / max) * ih;
    geo = { W, X, Y };

    let grid = '';
    for (let t = 0; t <= max; t += step) {
      grid += `<line x1="${PL}" x2="${W - PR}" y1="${Y(t)}" y2="${Y(t)}" stroke="#2a2a2f" stroke-dasharray="4 5"/>` +
              `<text x="${PL - 10}" y="${Y(t) + 4}" text-anchor="end" fill="#8d8d96" font-size="12">${t ? t / 1000 + 'k' : '0'}</text>`;
    }
    const line = data.map((v, i) => `${i ? 'L' : 'M'}${X(i).toFixed(1)} ${Y(v).toFixed(1)}`).join(' ');
    const area = `${line} L${X(n - 1)} ${Y(0)} L${X(0)} ${Y(0)} Z`;

    wrap.innerHTML = `
      <svg width="${W}" height="${H}" viewBox="0 0 ${W} ${H}">
        <defs><linearGradient id="rg" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#fff" stop-opacity=".22"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient></defs>
        ${grid}
        <path d="${area}" fill="url(#rg)"/>
        <path d="${line}" fill="none" stroke="#d9d9de" stroke-width="1.6" stroke-linejoin="round"/>
        <line id="hl" y1="${PT - 8}" y2="${Y(0)}" stroke="#e8e8ec" stroke-width="1.2"/>
        <circle id="hc" r="5" fill="#18181b" stroke="#fff" stroke-width="2"/>
        <rect class="hit" x="${PL}" y="0" width="${iw}" height="${H}" fill="transparent"/>
      </svg><div class="ctip" id="ctip"></div>`;

    const hit = wrap.querySelector('.hit');
    const move = (e) => {
      const x = e.clientX - wrap.getBoundingClientRect().left;
      hover = Math.max(0, Math.min(n - 1, Math.round(((x - PL) / iw) * (n - 1))));
      update();
    };
    hit.addEventListener('pointermove', move);
    hit.addEventListener('pointerdown', move);

    const ticks = [...new Set(Array.from({ length: 6 }, (_, k) => Math.round((k * (n - 1)) / 5)))];
    xl.innerHTML = ticks.map((i) => `<span data-i="${i}" style="left:${X(i)}px">${fmtD.format(dates[i])}</span>`).join('') +
      '<span class="xpill" id="xpill"></span>';
    update();
  }

  function update() {
    if (!geo) return;
    const { W, X, Y } = geo;
    const x = X(hover), y = Y(data[hover]);
    const hl = wrap.querySelector('#hl');
    hl.setAttribute('x1', x); hl.setAttribute('x2', x);
    const hc = wrap.querySelector('#hc');
    hc.setAttribute('cx', x); hc.setAttribute('cy', y);
    const tip = wrap.querySelector('#ctip');
    tip.innerHTML = `<b>${fmtL.format(dates[hover])}</b><span><i></i>Revenue</span><strong>${CURRENCY} ${data[hover].toLocaleString('en-US')}</strong>`;
    tip.style.left = `${x + 16 + 190 > W ? x - 16 - 190 : x + 16}px`;
    tip.style.top = `${Math.max(4, y - 36)}px`;
    const pill = xl.querySelector('#xpill');
    pill.textContent = fmtD.format(dates[hover]);
    pill.style.left = `${x}px`;
    xl.querySelectorAll('span[data-i]').forEach((s) => { s.style.opacity = Math.abs(parseFloat(s.style.left) - x) < 58 ? 0 : 1; });
  }

  c.querySelectorAll('#rev-range button').forEach((b) => b.addEventListener('click', () => {
    c.querySelectorAll('#rev-range button').forEach((o) => o.classList.toggle('on', o === b));
    load(+b.dataset.r);
  }));
  redrawRevenue = draw;
  load(30);
}

// ---------- Enquiries management (tabs + segmented bar) ----------
function mountEnquiries(c) {
  const seg = c.querySelector('#enq-seg');
  const boxes = c.querySelector('#enq-boxes');
  let tab = 'status';

  function render() {
    const rows = SAMPLE.enq[tab];
    seg.innerHTML = rows.map(([, v], i) => `<i data-i="${i}" style="flex:${v}"></i>`).join('');
    boxes.innerHTML = rows.map(([l, v], i) =>
      `<div class="sbox" data-i="${i}"><div class="tick"></div><span>${l}</span><b>${v} <small>enquiries</small></b></div>`).join('');
    boxes.querySelectorAll('.sbox').forEach((b) => {
      const bar = seg.children[+b.dataset.i];
      b.addEventListener('mouseenter', () => bar.classList.add('hl'));
      b.addEventListener('mouseleave', () => bar.classList.remove('hl'));
    });
  }
  c.querySelectorAll('#enq-tabs button').forEach((b) => b.addEventListener('click', () => {
    tab = b.dataset.t;
    c.querySelectorAll('#enq-tabs button').forEach((o) => o.classList.toggle('on', o === b));
    render();
  }));
  render();
}

// =====================================================================
// Sections and routing
// =====================================================================
function renderSection(id, child) {
  const item = NAV_ITEMS.find((i) => i.id === id);
  const childLabel = child && (NAV_CHILDREN[id] || []).find(([k]) => k === child);
  const title = childLabel ? `${item.label} · ${childLabel[1]}` : item.label;
  $('#page-title').textContent = title;
  const c = $('#section-content');

  if (id === 'dashboard') {
    renderDashboard(c);
  } else {
    redrawRevenue = null;
    c.innerHTML = `<div class="card"><div class="card-label">${title}</div><p class="placeholder">${SECTION_INFO[id]}<br>This section will be built next.</p></div>`;
  }
  $('#section-content').scrollTop = 0;
  $('.main').scrollTop = 0;
}

// Home and Dashboard are different destinations
function go(id, child = null) {
  current = id;
  currentChild = child;
  if (NAV_CHILDREN[id]) openSet.add(id);
  if (id === 'home') {
    $('#view-workspace').classList.remove('active');
    $('#view-home').classList.add('active');
    renderLanding();
  } else {
    $('#view-home').classList.remove('active');
    $('#view-workspace').classList.add('active');
    if (window.matchMedia('(max-width: 900px)').matches) sidebarCollapsed = true;
    renderSidebar();
    renderSection(id, child);
  }
  window.scrollTo(0, 0);
}

// ---------- Init ----------
const visit = $('#visit-site');
visit.href = WEBSITE_URL;
visit.innerHTML = `${ICONS.external}<span>Visit website</span>`;

window.addEventListener('resize', () => { if (current === 'dashboard' && redrawRevenue) redrawRevenue(); });
document.addEventListener('keydown', (e) => {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k' && current !== 'home') {
    e.preventDefault();
    if (sidebarCollapsed) toggleSidebar();
    const q = $('#sb-q');
    if (q) q.focus();
  }
});
go('dashboard');
