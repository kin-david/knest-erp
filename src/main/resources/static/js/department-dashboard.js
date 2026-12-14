/* =============================================================================
   BOX OF ART ERP: Shared Departmental Dashboard Interactivity
   Powers sidebar/pill/module-card navigation, live module workspaces (create,
   filter, status updates), live table search, and notifications across all
   department portals (ICT, HR, Research, Supply Chain, Marketing, Legal, FMD).
   ============================================================================= */

(function () {
  "use strict";

  var LABEL_TO_MODULE = {
    "support tickets": "tickets",
    "tickets": "tickets",
    "projects": "projects",
    "assets": "assets",
    "asset register": "assets",
    "systems": "systems",
    "network & systems": "systems",
    "reports": "reports",
    "staff records": "staff",
    "staff": "staff",
    "leave requests": "leave",
    "leave": "leave",
    "payroll": "payroll",
    "recruitment": "recruitment",
    "budget": "leave",
    "research projects": "projects",
    "publications": "publications",
    "strategy": "strategy",
    "grants": "grants",
    "requisitions": "requisitions",
    "purchase orders": "orders",
    "suppliers": "suppliers",
    "inventory": "inventory",
    "campaigns": "campaigns",
    "events": "events",
    "brand assets": "assets",
    "analytics": "analytics",
    "social media": "social",
    "social": "social",
    "leads": "leads",
    "leads & enquiries": "leads",
    "contracts": "contracts",
    "board papers": "board",
    "compliance": "compliance",
    "correspondence": "correspondence",
    "portfolio": "portfolio",
    "investments": "investments",
    "appraisals": "appraisals",
    "approvals": "approvals"
  };

  var availableModules = [];
  var activeModule = null;
  var currentItems = [];

  function getCsrfHeaders() {
    var headers = { "Content-Type": "application/json", "Accept": "application/json" };
    var tokenMeta = document.querySelector('meta[name="_csrf"]');
    var headerMeta = document.querySelector('meta[name="_csrf_header"]');
    if (tokenMeta && headerMeta && tokenMeta.content && headerMeta.content) {
      headers[headerMeta.content] = tokenMeta.content;
    }
    return headers;
  }

  function statusClass(status) {
    var s = String(status || "").toLowerCase();
    if (s === "resolved" || s === "completed" || s === "active" || s === "healthy"
        || s === "published" || s === "on track" || s === "delivered" || s === "executed"
        || s === "compliant" || s === "closed" || s === "authorized" || s === "in stock") {
      return "status status-completed";
    }
    if (s === "approved" || s === "confirmed" || s === "submitted" || s === "recommended" || s === "assigned") {
      return "status status-approved";
    }
    if (s === "escalated" || s === "rejected") {
      return "status status-rejected";
    }
    return "status status-pending";
  }

  function injectStyles() {
    if (document.getElementById("dept-module-styles")) { return; }
    var style = document.createElement("style");
    style.id = "dept-module-styles";
    style.textContent = [
      ".dept-module-panel{margin:0 24px 20px;padding:20px 22px;background:#fff;border:1px solid var(--line,#E2DDD4);border-radius:20px;box-shadow:var(--shadow,0 6px 20px rgba(24,26,27,.06));}",
      ".dept-module-head{display:flex;flex-wrap:wrap;align-items:flex-start;justify-content:space-between;gap:12px;margin-bottom:14px;}",
      ".dept-module-tabs{display:flex;flex-wrap:wrap;gap:8px;margin-bottom:14px;}",
      ".dept-module-tab{padding:7px 14px;border-radius:999px;border:1px solid var(--line,#E2DDD4);background:#fff;color:var(--text-muted,#626466);font-size:.84rem;font-weight:600;cursor:pointer;}",
      ".dept-module-tab.is-active{background:var(--green-dark,#181A1B);color:#fff;border-color:var(--green-dark,#181A1B);}",
      ".dept-module-close{padding:7px 14px;border-radius:999px;border:1px solid var(--line,#E2DDD4);background:#fff;color:var(--text-muted,#626466);font-size:.82rem;font-weight:600;cursor:pointer;}",
      ".dept-module-close:hover{background:var(--green-pale,#F7F2E8);color:var(--green-dark,#181A1B);}",
      ".dept-module-summary{display:grid;grid-template-columns:repeat(auto-fit,minmax(140px,1fr));gap:10px;margin-bottom:14px;}",
      ".dept-module-stat{padding:11px 14px;border-radius:12px;background:var(--cream,#F4F2EE);border:1px solid var(--line,#E2DDD4);}",
      ".dept-module-stat span{display:block;font-size:.75rem;color:var(--text-muted,#626466);}",
      ".dept-module-stat strong{font-size:1.1rem;color:var(--green-dark,#181A1B);}",
      ".dept-module-form{display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:10px;align-items:end;padding:12px;margin-bottom:14px;border-radius:14px;background:#FAF8F4;border:1px solid var(--line,#E2DDD4);}",
      ".dept-module-field{display:flex;flex-direction:column;gap:4px;}",
      ".dept-module-field label{font-size:.76rem;font-weight:600;color:var(--text-muted,#626466);}",
      ".dept-module-field input,.dept-module-filter{height:36px;padding:0 10px;border:1px solid var(--line,#E2DDD4);border-radius:9px;background:#fff;font-size:.86rem;}",
      ".dept-module-submit{height:36px;padding:0 15px;border:0;border-radius:9px;background:var(--green,#B88943);color:#fff;font-weight:600;cursor:pointer;}",
      ".dept-module-submit:hover{background:var(--green-dark,#181A1B);}",
      ".dept-module-action{padding:5px 11px;border:1px solid var(--line,#E2DDD4);border-radius:999px;background:var(--green-pale,#F7F2E8);color:var(--green-dark,#181A1B);font-size:.78rem;font-weight:600;cursor:pointer;}",
      ".dept-module-action:hover{background:var(--green-dark,#181A1B);color:#fff;}",
      ".dept-module-msg{margin-bottom:10px;padding:9px 13px;border-radius:10px;background:var(--green-pale,#F7F2E8);color:var(--green-dark,#181A1B);font-size:.85rem;font-weight:500;}",
      ".dept-module-msg.is-error{background:#FAE9E8;color:#A83834;}",
      ".dept-notif-pop{position:absolute;top:calc(100% + 8px);right:0;z-index:80;width:300px;padding:14px;background:#fff;border:1px solid var(--line,#E2DDD4);border-radius:14px;box-shadow:0 12px 30px rgba(24,26,27,.14);text-align:left;}",
      ".dept-notif-head{display:flex;justify-content:space-between;align-items:center;margin-bottom:10px;font-size:.85rem;font-weight:700;}",
      ".dept-notif-item{padding:8px 10px;border-radius:10px;background:#FAF8F4;margin-bottom:6px;font-size:.8rem;}",
      ".dept-notif-item.is-read{opacity:.65;}"
    ].join("");
    document.head.appendChild(style);
  }

  function ensureModulePanel() {
    var existing = document.getElementById("dept-module-panel");
    if (existing) { return existing; }

    var panel = document.createElement("section");
    panel.id = "dept-module-panel";
    panel.className = "dept-module-panel";
    panel.hidden = true;
    panel.innerHTML =
      '<div class="dept-module-head">' +
        '<div>' +
          '<h2 class="card-title" id="dm-title">Department Module</h2>' +
          '<p class="card-meta" id="dm-subtitle"></p>' +
        '</div>' +
        '<button type="button" class="dept-module-close" id="dm-close">Close Module</button>' +
      '</div>' +
      '<div class="dept-module-tabs" id="dm-tabs" role="tablist"></div>' +
      '<div class="dept-module-msg" id="dm-msg" hidden></div>' +
      '<div class="dept-module-summary" id="dm-summary"></div>' +
      '<form class="dept-module-form" id="dm-form">' +
        '<div class="dept-module-field"><label for="dm-in-title">Title / Description</label><input id="dm-in-title" type="text" required></div>' +
        '<div class="dept-module-field"><label for="dm-in-owner" id="dm-owner-lbl">Owner</label><input id="dm-in-owner" type="text" required></div>' +
        '<div class="dept-module-field"><label for="dm-in-cat">Category</label><input id="dm-in-cat" type="text" placeholder="General"></div>' +
        '<div class="dept-module-field"><label for="dm-in-metric" id="dm-metric-lbl">Metric / Priority</label><input id="dm-in-metric" type="text" placeholder="Standard"></div>' +
        '<div class="dept-module-field"><label for="dm-in-date">Date</label><input id="dm-in-date" type="date"></div>' +
        '<button type="submit" class="dept-module-submit">Add Record</button>' +
      '</form>' +
      '<div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px;">' +
        '<span class="card-meta">Module records</span>' +
        '<select class="dept-module-filter" id="dm-filter" aria-label="Filter by status"><option value="ALL">All statuses</option></select>' +
      '</div>' +
      '<div class="table-wrap" tabindex="0"><table class="table"><thead><tr id="dm-thead"></tr></thead><tbody id="dm-tbody"></tbody></table></div>';

    var anchor = document.querySelector(".module-grid") || document.querySelector(".stats") || document.querySelector(".topbar");
    if (anchor && anchor.parentNode) {
      anchor.parentNode.insertBefore(panel, anchor.nextSibling);
    } else {
      document.body.appendChild(panel);
    }

    document.getElementById("dm-close").addEventListener("click", function () {
      panel.hidden = true;
      activeModule = null;
      setActiveLinks(null);
    });

    document.getElementById("dm-filter").addEventListener("change", renderRows);
    document.getElementById("dm-form").addEventListener("submit", handleCreate);
    return panel;
  }

  function showMessage(text, isError) {
    var msg = document.getElementById("dm-msg");
    if (!msg) { return; }
    if (!text) { msg.hidden = true; msg.textContent = ""; return; }
    msg.textContent = text;
    msg.className = isError ? "dept-module-msg is-error" : "dept-module-msg";
    msg.hidden = false;
  }

  function setActiveLinks(moduleKey) {
    Array.prototype.forEach.call(document.querySelectorAll(".sidebar .nav-link, .pills .pill, .rail .rail-link"), function (link) {
      var mapped = resolveModuleForElement(link);
      var isHome = !mapped && /dashboard|home/i.test(link.textContent || "");
      var active = moduleKey ? mapped === moduleKey : isHome;
      link.classList.toggle("is-active", active);
      if (link.classList.contains("rail-link")) {
        if (active) { link.setAttribute("aria-current", "page"); }
        else { link.removeAttribute("aria-current"); }
      }
    });
  }

  function renderTabs() {
    var tabs = document.getElementById("dm-tabs");
    if (!tabs) { return; }
    tabs.textContent = "";
    availableModules.forEach(function (mod) {
      var btn = document.createElement("button");
      btn.type = "button";
      btn.className = "dept-module-tab" + (activeModule && activeModule.key === mod.key ? " is-active" : "");
      btn.textContent = mod.label;
      btn.addEventListener("click", function () { openModule(mod.key, false); });
      tabs.appendChild(btn);
    });
  }

  function renderSummary(data) {
    var box = document.getElementById("dm-summary");
    if (!box) { return; }
    box.textContent = "";
    [
      { label: "Total Records", value: String(data.count || 0) },
      { label: "Pending / Active", value: String(data.pendingCount || 0) },
      { label: "Completed / Verified", value: String(data.completedCount || 0) }
    ].forEach(function (m) {
      var div = document.createElement("div");
      div.className = "dept-module-stat";
      var sp = document.createElement("span");
      sp.textContent = m.label;
      var st = document.createElement("strong");
      st.textContent = m.value;
      div.appendChild(sp);
      div.appendChild(st);
      box.appendChild(div);
    });
  }

  function populateFilter() {
    var sel = document.getElementById("dm-filter");
    if (!sel) { return; }
    var prev = sel.value || "ALL";
    var seen = { ALL: true };
    sel.textContent = "";
    var all = document.createElement("option");
    all.value = "ALL";
    all.textContent = "All statuses";
    sel.appendChild(all);
    currentItems.forEach(function (item) {
      if (item.status && !seen[item.status]) {
        seen[item.status] = true;
        var opt = document.createElement("option");
        opt.value = item.status;
        opt.textContent = item.status;
        sel.appendChild(opt);
      }
    });
    sel.value = seen[prev] ? prev : "ALL";
  }

  function renderRows() {
    if (!activeModule) { return; }
    var head = document.getElementById("dm-thead");
    var body = document.getElementById("dm-tbody");
    var filterVal = (document.getElementById("dm-filter") || {}).value || "ALL";
    if (!head || !body) { return; }

    head.textContent = "";
    body.textContent = "";
    ["Reference & Item", activeModule.ownerLabel, "Category", "Date", activeModule.metricLabel, "Status", "Action"]
      .forEach(function (col) {
        var th = document.createElement("th");
        th.scope = "col";
        th.textContent = col;
        head.appendChild(th);
      });

    var filtered = currentItems.filter(function (item) {
      return filterVal === "ALL" || String(item.status).toLowerCase() === filterVal.toLowerCase();
    });

    if (!filtered.length) {
      var emptyTr = document.createElement("tr");
      var emptyTd = document.createElement("td");
      emptyTd.colSpan = 7;
      emptyTd.textContent = "No records match the current filter.";
      emptyTr.appendChild(emptyTd);
      body.appendChild(emptyTr);
      return;
    }

    filtered.forEach(function (item) {
      var tr = document.createElement("tr");

      var th = document.createElement("th");
      th.scope = "row";
      var t = document.createElement("span");
      t.className = "status-label";
      t.textContent = item.title + " ";
      var ref = document.createElement("span");
      ref.className = "tx-ref";
      ref.textContent = item.id;
      th.appendChild(t);
      th.appendChild(ref);
      tr.appendChild(th);

      [item.owner, item.category, item.date, item.metric].forEach(function (val) {
        var td = document.createElement("td");
        td.textContent = val;
        tr.appendChild(td);
      });

      var statusTd = document.createElement("td");
      var badge = document.createElement("span");
      badge.className = statusClass(item.status);
      badge.textContent = item.status;
      statusTd.appendChild(badge);
      tr.appendChild(statusTd);

      var actTd = document.createElement("td");
      if (String(item.status).toLowerCase() !== String(activeModule.nextActionStatus).toLowerCase()) {
        var btn = document.createElement("button");
        btn.type = "button";
        btn.className = "dept-module-action";
        btn.textContent = activeModule.nextActionLabel;
        btn.addEventListener("click", function () {
          updateItemStatus(activeModule.key, item.id, activeModule.nextActionStatus);
        });
        actTd.appendChild(btn);
      } else {
        var done = document.createElement("span");
        done.className = "tx-ref";
        done.textContent = "Done";
        actTd.appendChild(done);
      }
      tr.appendChild(actTd);

      body.appendChild(tr);
    });
  }

  function openModule(moduleKey, shouldScroll) {
    injectStyles();
    var panel = ensureModulePanel();
    showMessage("", false);

    fetch("/departments/api/modules/" + encodeURIComponent(moduleKey), {
      credentials: "same-origin",
      headers: { "Accept": "application/json" }
    })
      .then(function (res) {
        if (!res.ok) { throw new Error("Unable to load module (" + res.status + ")."); }
        return res.json();
      })
      .then(function (data) {
        activeModule = data.definition;
        currentItems = Array.isArray(data.items) ? data.items : [];
        panel.hidden = false;
        document.getElementById("dm-title").textContent = activeModule.label;
        document.getElementById("dm-subtitle").textContent = activeModule.subtitle;
        document.getElementById("dm-owner-lbl").textContent = activeModule.ownerLabel;
        document.getElementById("dm-metric-lbl").textContent = activeModule.metricLabel;
        setActiveLinks(activeModule.key);
        renderTabs();
        renderSummary(data);
        populateFilter();
        renderRows();
        if (shouldScroll) {
          panel.scrollIntoView({ behavior: "smooth", block: "start" });
        }
      })
      .catch(function (err) {
        panel.hidden = false;
        showMessage(err.message || "Unable to open module.", true);
      });
  }

  function handleCreate(e) {
    e.preventDefault();
    if (!activeModule) { return; }
    var payload = {
      title: document.getElementById("dm-in-title").value.trim(),
      owner: document.getElementById("dm-in-owner").value.trim(),
      category: document.getElementById("dm-in-cat").value.trim(),
      metric: document.getElementById("dm-in-metric").value.trim(),
      date: document.getElementById("dm-in-date").value
    };

    fetch("/departments/api/modules/" + encodeURIComponent(activeModule.key), {
      method: "POST",
      credentials: "same-origin",
      headers: getCsrfHeaders(),
      body: JSON.stringify(payload)
    })
      .then(function (res) {
        return res.json().then(function (data) {
          if (!res.ok) { throw new Error(data.error || "Unable to save record."); }
          return data;
        });
      })
      .then(function (data) {
        document.getElementById("dm-form").reset();
        currentItems = Array.isArray(data.items) ? data.items : [];
        renderSummary(data);
        populateFilter();
        renderRows();
        showMessage("Added record " + (data.created ? data.created.id : "") + ".", false);
      })
      .catch(function (err) {
        showMessage(err.message || "Unable to save record.", true);
      });
  }

  function updateItemStatus(moduleKey, id, nextStatus) {
    fetch("/departments/api/modules/" + encodeURIComponent(moduleKey) + "/" + encodeURIComponent(id) + "/status", {
      method: "PATCH",
      credentials: "same-origin",
      headers: getCsrfHeaders(),
      body: JSON.stringify({ status: nextStatus })
    })
      .then(function (res) {
        return res.json().then(function (data) {
          if (!res.ok) { throw new Error(data.error || "Status update failed."); }
          return data;
        });
      })
      .then(function (data) {
        currentItems = Array.isArray(data.items) ? data.items : [];
        renderSummary(data);
        populateFilter();
        renderRows();
        showMessage("Updated " + id + " to " + nextStatus + ".", false);
      })
      .catch(function (err) {
        showMessage(err.message || "Status update failed.", true);
      });
  }

  function resolveModuleForElement(el) {
    if (!el) { return null; }
    var explicit = el.getAttribute("data-module-trigger");
    if (explicit) { return explicit; }
    var textSource = el.querySelector(".nav-label") || el.querySelector("strong") || el;
    var label = (textSource.textContent || "").trim().toLowerCase();
    return LABEL_TO_MODULE[label] || null;
  }

  function bindNavigationAndCards() {
    Array.prototype.forEach.call(
      document.querySelectorAll(".sidebar .nav-link, .pills .pill, .rail .rail-link, .module-card, .card-link, .sec-head .link"),
      function (el) {
        var href = el.getAttribute("href") || "";
        if (href === "/" || href.indexOf("/auth/") !== -1) { return; }

        el.addEventListener("click", function (e) {
          var label = (el.textContent || "").trim().toLowerCase();
          if (label === "dashboard" || label === "home") {
            e.preventDefault();
            var panel = document.getElementById("dept-module-panel");
            if (panel) { panel.hidden = true; }
            activeModule = null;
            setActiveLinks(null);
            window.scrollTo({ top: 0, behavior: "smooth" });
            return;
          }

          var modKey = resolveModuleForElement(el);
          if (!modKey && (el.classList.contains("card-link") || el.classList.contains("link")) && availableModules.length) {
            modKey = availableModules[0].key;
          }
          if (modKey) {
            e.preventDefault();
            openModule(modKey, true);
          }
        });
      }
    );
  }

  function bindSearchAndNotifications() {
    var searchForm = document.querySelector(".topbar .search, .top .search");
    var searchInput = document.getElementById("search") || document.querySelector('.top .search input[type="search"]');
    if (searchInput) {
      var filterTables = function () {
        var q = searchInput.value.trim().toLowerCase();
        Array.prototype.forEach.call(document.querySelectorAll("table.table tbody tr, table tbody tr, .jobs li, .workers li"), function (row) {
          row.hidden = !!(q && row.textContent.toLowerCase().indexOf(q) === -1);
        });
      };
      searchInput.addEventListener("input", filterTables);
      if (searchForm) {
        searchForm.addEventListener("submit", function (e) {
          e.preventDefault();
          var q = searchInput.value.trim().toLowerCase();
          var match = availableModules.find(function (m) {
            return m.key === q || m.label.toLowerCase().indexOf(q) !== -1;
          });
          if (match) {
            openModule(match.key, true);
            return;
          }
          filterTables();
        });
      }
    }

    var bellBtn = document.querySelector(".topbar-actions .icon-btn, .topbar-right .bell, .tools .bell");
    if (bellBtn && bellBtn.parentNode) {
      injectStyles();
      var wrap = document.createElement("div");
      wrap.style.position = "relative";
      wrap.style.display = "inline-flex";
      bellBtn.parentNode.insertBefore(wrap, bellBtn);
      wrap.appendChild(bellBtn);

      var pop = document.createElement("div");
      pop.className = "dept-notif-pop";
      pop.hidden = true;
      pop.innerHTML =
        '<div class="dept-notif-head"><span>Notifications</span>' +
        '<button type="button" class="dept-module-close" id="dm-notif-readall" style="padding:3px 9px;font-size:.74rem;">Mark read</button></div>' +
        '<div class="dept-notif-item">Department session verified and active.</div>' +
        '<div class="dept-notif-item">Module queue updated with pending actions.</div>';
      wrap.appendChild(pop);

      bellBtn.addEventListener("click", function (e) {
        e.stopPropagation();
        pop.hidden = !pop.hidden;
      });
      pop.querySelector("#dm-notif-readall").addEventListener("click", function () {
        Array.prototype.forEach.call(pop.querySelectorAll(".dept-notif-item"), function (it) {
          it.classList.add("is-read");
        });
        var dot = bellBtn.querySelector(".notif-dot, .bell-dot");
        if (dot) { dot.style.display = "none"; }
        pop.hidden = true;
      });
      document.addEventListener("click", function (e) {
        if (!pop.hidden && !wrap.contains(e.target)) { pop.hidden = true; }
      });
    }
  }

  document.addEventListener("DOMContentLoaded", function () {
    fetch("/departments/api/modules", {
      credentials: "same-origin",
      headers: { "Accept": "application/json" }
    })
      .then(function (res) { return res.ok ? res.json() : null; })
      .then(function (data) {
        if (data && Array.isArray(data.modules)) {
          availableModules = data.modules;
        }
      })
      .catch(function () {});

    bindNavigationAndCards();
    bindSearchAndNotifications();
  });
})();
