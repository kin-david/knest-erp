/* ==========================================================
   BOX OF ART ERP: ICT department page (plain JavaScript, no libraries)

   Everything on this page is SAMPLE data so the design can be
   built before the Spring Boot backend exists. To connect real
   data later, call the hooks at the bottom (window.BOX_OF_ART_ICT)
   from your fetch() code. Text is always inserted with
   textContent, never innerHTML.
   ========================================================== */
(function () {
  "use strict";

  var NS = "http://www.w3.org/2000/svg";
  var MONTHS = ["January", "February", "March", "April", "May", "June", "July",
                "August", "September", "October", "November", "December"];
  var DAYS_SHORT = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];
  var TYPE_LABEL = { meeting: "Meeting", maint: "Maintenance", deadline: "Deadline",
                     review: "Review", release: "Release", training: "Training" };

  /* ---------- 1. Sample data ---------- */
  var profile = {
    name: "Staff Member 01", role: "ICT Manager",
    email: "ict.manager@example.com", phone: "+254 700 000 000"
  };

  var projects = {
    ongoing: [
      { name: "ERP Rollout", date: "2026-12-05", stage: "Testing", progress: 90, daysLeft: 2, team: ["KA", "LM", "NO"], fav: true },
      { name: "Network Upgrade", date: "2026-12-08", stage: "Cabling", progress: 50, daysLeft: 5, team: ["PQ", "RS", "TU"], fav: false },
      { name: "Backup & DR", date: "2026-12-12", stage: "Planning", progress: 70, daysLeft: 8, team: ["VW", "XY", "ZA"], fav: false }
    ],
    completed: [
      { name: "Wi-Fi Refresh", date: "2026-10-18", stage: "Handed over", progress: 100, daysLeft: 0, team: ["KA", "PQ"], fav: false },
      { name: "Email Migration", date: "2026-09-02", stage: "Closed", progress: 100, daysLeft: 0, team: ["LM", "RS"], fav: true },
      { name: "Laptop Refresh", date: "2026-08-21", stage: "Closed", progress: 100, daysLeft: 0, team: ["NO", "TU"], fav: false }
    ],
    hold: [
      { name: "Data Centre Move", date: "2026-11-14", stage: "Awaiting budget", progress: 30, daysLeft: 45, team: ["VW", "XY"], fav: false },
      { name: "Digital Signatures", date: "2026-11-20", stage: "Vendor review", progress: 20, daysLeft: 60, team: ["ZA", "KA"], fav: false }
    ]
  };

  var messages = [
    { id: 1, from: "Network Upgrade", text: "Vendor confirms the cabling schedule for Thursday. Please approve building access.", status: "pending", unread: true, pinned: false },
    { id: 2, from: "Help Desk", text: "Ticket #1042: the 2nd-floor printer is offline. Needs attention today.", status: "pending", unread: true, pinned: false },
    { id: 3, from: "Backup Service", text: "Nightly backup finished with 1 warning. Review the log when possible.", status: "pending", unread: false, pinned: false },
    { id: 4, from: "Procurement", text: "Laptop order delivered and ready for asset tagging.", status: "resolved", unread: false, pinned: false }
  ];

  /* Sample events repeat every month so any month you browse has content.
     Real events (setEvents) replace them. */
  var SAMPLE_PATTERN = [
    { d: 3, type: "training", title: "Security awareness session" },
    { d: 5, type: "deadline", title: "Software licence renewals due" },
    { d: 8, type: "meeting", title: "Weekly ICT stand-up" },
    { d: 10, type: "maint", title: "Server patching window" },
    { d: 13, type: "review", title: "Access rights review" },
    { d: 15, type: "maint", title: "Network health check" },
    { d: 17, type: "meeting", title: "Vendor coordination meeting" },
    { d: 20, type: "maint", title: "Backup restore test" },
    { d: 22, type: "meeting", title: "Project steering meeting" },
    { d: 23, type: "release", title: "ERP release window" },
    { d: 25, type: "maint", title: "Firewall rule review" },
    { d: 27, type: "review", title: "Incident post-mortem" },
    { d: 29, type: "meeting", title: "Month-end ICT report meeting" }
  ];

  /* ---------- 2. State ---------- */
  var today = new Date();
  var state = {
    year: today.getFullYear(),
    month: today.getMonth(),
    selected: iso(today),
    group: "ongoing",
    sortByDays: false,
    favOnly: false,
    status: "pending",
    activeMsg: 2,
    customEvents: null,       // set by BOX_OF_ART_ICT.setEvents
    onAction: null
  };

  /* ---------- 3. Helpers ---------- */
  function $(id) { return document.getElementById(id); }

  function el(tag, cls, text) {
    var e = document.createElement(tag);
    if (cls) { e.className = cls; }
    if (text !== undefined && text !== null) { e.textContent = text; }
    return e;
  }

  function icon(name) {
    var s = document.createElementNS(NS, "svg");
    s.setAttribute("class", "icon");
    var u = document.createElementNS(NS, "use");
    u.setAttribute("href", "#i-" + name);
    s.appendChild(u);
    return s;
  }

  function pad(n) { return (n < 10 ? "0" : "") + n; }
  function iso(d) { return d.getFullYear() + "-" + pad(d.getMonth() + 1) + "-" + pad(d.getDate()); }
  function parseIso(s) {
    var p = s.split("-");
    return new Date(Number(p[0]), Number(p[1]) - 1, Number(p[2]));
  }
  function daysIn(y, m) { return new Date(y, m + 1, 0).getDate(); }
  function nice(s) {
    var d = parseIso(s);
    return MONTHS[d.getMonth()].slice(0, 3) + " " + pad(d.getDate()) + ", " + d.getFullYear();
  }
  function long(d) {
    return DAYS_SHORT[(d.getDay() + 6) % 7] + " " + d.getDate() + " " + MONTHS[d.getMonth()] + " " + d.getFullYear();
  }
  function emit(type, detail) {
    if (typeof state.onAction === "function") {
      try { state.onAction({ type: type, detail: detail || {} }); } catch (e) { /* ignore hook errors */ }
    }
  }

  var toastTimer = null;
  function toast(text) {
    var t = $("toast");
    if (!t) {
      t = el("div", "toast");
      t.id = "toast";
      t.setAttribute("role", "status");
      document.body.appendChild(t);
    }
    t.textContent = text;
    t.classList.add("is-on");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { t.classList.remove("is-on"); }, 2600);
  }

  /* ---------- 4. Profile ---------- */
  function renderProfile() {
    $("profile-name").textContent = profile.name;
    $("profile-role").textContent = profile.role;
    $("profile-avatar").textContent = profile.name.split(/\s+/).map(function (w) { return w.charAt(0); }).join("").slice(0, 2).toUpperCase();
    $("d-name").textContent = profile.name;
    $("d-role").textContent = profile.role;
    $("d-email").textContent = profile.email;
    $("d-phone").textContent = profile.phone;
    var mail = "mailto:" + profile.email, tel = "tel:" + profile.phone.replace(/[^\d+]/g, "");
    $("contact-mail").setAttribute("href", mail);
    $("d-email-link").setAttribute("href", mail);
    $("contact-phone").setAttribute("href", tel);
    $("d-phone-link").setAttribute("href", tel);
  }

  /* ---------- 5. Projects ---------- */
  var THEMES = ["theme-yellow", "theme-blue", "theme-pink"];

  function renderProjects() {
    var list = $("proj-list");
    list.textContent = "";
    var items = (projects[state.group] || []).slice();
    if (state.favOnly) { items = items.filter(function (p) { return p.fav; }); }
    if (state.sortByDays) { items.sort(function (a, b) { return a.daysLeft - b.daysLeft; }); }

    if (!items.length) {
      list.appendChild(el("li", "proj-empty", state.favOnly ? "No favourite projects in this group." : "No projects in this group."));
      return;
    }

    items.forEach(function (p, i) {
      var pct = Math.max(0, Math.min(100, Math.round(Number(p.progress) / 5) * 5));
      var li = el("li", "proj " + THEMES[i % THEMES.length]);

      var top = el("div", "proj-top");
      top.appendChild(el("span", "date-chip", nice(p.date)));
      var dots = el("button", "plain-btn");
      dots.type = "button";
      dots.setAttribute("aria-label", "More options for " + p.name);
      dots.appendChild(icon("dots"));
      top.appendChild(dots);
      li.appendChild(top);

      var title = el("div", "proj-title");
      title.appendChild(el("h3", "proj-name", p.name));
      var info = el("span", "proj-info");
      info.setAttribute("aria-hidden", "true");
      info.appendChild(icon("info"));
      title.appendChild(info);
      li.appendChild(title);

      var row = el("div", "proj-row");
      row.appendChild(el("span", "proj-stage", p.stage));
      row.appendChild(el("span", "progress-chip", pct + "% Progress"));
      li.appendChild(row);

      var bar = el("div", "bar");
      bar.setAttribute("role", "progressbar");
      bar.setAttribute("aria-label", p.name + " progress");
      bar.setAttribute("aria-valuemin", "0");
      bar.setAttribute("aria-valuemax", "100");
      bar.setAttribute("aria-valuenow", String(pct));
      bar.appendChild(el("span", "bar-fill w-" + pct));
      li.appendChild(bar);

      var foot = el("div", "proj-foot");
      var team = el("div", "team");
      (p.team || []).slice(0, 3).forEach(function (t, k) {
        team.appendChild(el("span", "mini-av av-" + (k % 5), String(t).slice(0, 2).toUpperCase()));
      });
      team.appendChild(el("span", "mini-av av-plus", "+"));
      foot.appendChild(team);
      foot.appendChild(el("span", "days-chip", p.daysLeft > 0 ? p.daysLeft + " Days Left" : "Done"));
      li.appendChild(foot);

      list.appendChild(li);
    });
  }

  /* ---------- 6. Calendar ---------- */
  function eventsForMonth(y, m) {
    var map = {};
    if (state.customEvents) {
      state.customEvents.forEach(function (e) {
        var d = parseIso(e.date);
        if (d.getFullYear() === y && d.getMonth() === m) {
          (map[iso(d)] = map[iso(d)] || []).push({ type: e.type, title: e.title });
        }
      });
      return map;
    }
    var dim = daysIn(y, m);
    SAMPLE_PATTERN.forEach(function (e) {
      if (e.d <= dim) {
        map[y + "-" + pad(m + 1) + "-" + pad(e.d)] = [{ type: e.type, title: e.title }];
      }
    });
    return map;
  }

  function renderCalendar(focusSelected) {
    var y = state.year, m = state.month;
    var events = eventsForMonth(y, m);
    var grid = $("cal-grid");
    grid.textContent = "";

    DAYS_SHORT.forEach(function (d) {
      var h = el("span", "dow", d.charAt(0));
      h.setAttribute("aria-hidden", "true");
      grid.appendChild(h);
    });

    var offset = (new Date(y, m, 1).getDay() + 6) % 7;     // Monday first
    var todayIso = iso(new Date());
    var sel = state.selected;
    var inMonthSelected = sel.indexOf(y + "-" + pad(m + 1)) === 0;
    var tabTarget = inMonthSelected ? sel : y + "-" + pad(m + 1) + "-01";

    for (var i = 0; i < 42; i++) {
      var d = new Date(y, m, 1 - offset + i);
      var key = iso(d);
      var other = d.getMonth() !== m;
      var evs = events[key] || [];
      var cls = "day";
      if (other) { cls += " is-other"; }
      if (evs.length) { cls += " ev-" + evs[0].type; }
      if (key === todayIso) { cls += " is-today"; }
      if (key === sel) { cls += " is-selected"; }

      var b = el("button", cls);
      b.type = "button";
      b.setAttribute("data-date", key);
      b.setAttribute("tabindex", key === tabTarget ? "0" : "-1");
      b.setAttribute("aria-pressed", key === sel ? "true" : "false");
      var label = long(d);
      if (evs.length) {
        label += ": " + evs.map(function (e) { return e.title + " (" + (TYPE_LABEL[e.type] || e.type) + ")"; }).join(", ");
      }
      b.setAttribute("aria-label", label);
      if (evs.length) { b.title = evs[0].title; }
      b.appendChild(el("span", "day-num", String(d.getDate())));
      grid.appendChild(b);
    }

    $("cal-month").textContent = MONTHS[m];
    $("head-month").textContent = MONTHS[m] + " " + y;
    $("slot-month").textContent = MONTHS[m] + ", " + y;

    var meetings = 0;
    Object.keys(events).forEach(function (k) {
      events[k].forEach(function (e) { if (e.type === "meeting") { meetings += 1; } });
    });
    $("meetings-count").textContent = String(meetings);

    renderDayDetail(events);
    if (focusSelected) {
      var f = grid.querySelector('[data-date="' + state.selected + '"]');
      if (f) { f.focus(); }
    }
  }

  function renderDayDetail(events) {
    var d = parseIso(state.selected);
    events = events || eventsForMonth(d.getFullYear(), d.getMonth());
    var evs = events[state.selected] || [];
    $("cal-detail").textContent = evs.length
      ? long(d) + ": " + evs.map(function (e) { return e.title + " (" + (TYPE_LABEL[e.type] || e.type) + ")"; }).join("; ")
      : "No events on " + long(d) + ".";
  }

  function selectDate(isoDate, focus) {
    var d = parseIso(isoDate);
    state.selected = isoDate;
    var changedMonth = d.getFullYear() !== state.year || d.getMonth() !== state.month;
    state.year = d.getFullYear();
    state.month = d.getMonth();
    renderCalendar(focus);
    if (changedMonth) { emit("month-change", { year: state.year, month: state.month + 1 }); }
    emit("select-date", { date: isoDate });
  }

  function shiftMonth(delta) {
    var d = new Date(state.year, state.month + delta, 1);
    state.year = d.getFullYear();
    state.month = d.getMonth();
    var keep = Math.min(parseIso(state.selected).getDate(), daysIn(state.year, state.month));
    state.selected = state.year + "-" + pad(state.month + 1) + "-" + pad(keep);
    renderCalendar(false);
    emit("month-change", { year: state.year, month: state.month + 1 });
  }

  function onGridKey(e) {
    var t = e.target.closest ? e.target.closest(".day") : null;
    if (!t) { return; }
    var d = parseIso(t.getAttribute("data-date"));
    var next = null;
    switch (e.key) {
      case "ArrowLeft": next = new Date(d.getFullYear(), d.getMonth(), d.getDate() - 1); break;
      case "ArrowRight": next = new Date(d.getFullYear(), d.getMonth(), d.getDate() + 1); break;
      case "ArrowUp": next = new Date(d.getFullYear(), d.getMonth(), d.getDate() - 7); break;
      case "ArrowDown": next = new Date(d.getFullYear(), d.getMonth(), d.getDate() + 7); break;
      case "Home": next = new Date(d.getFullYear(), d.getMonth(), d.getDate() - ((d.getDay() + 6) % 7)); break;
      case "End": next = new Date(d.getFullYear(), d.getMonth(), d.getDate() + (6 - ((d.getDay() + 6) % 7))); break;
      case "PageUp": next = new Date(d.getFullYear(), d.getMonth() - 1, Math.min(d.getDate(), daysIn(d.getFullYear(), d.getMonth() - 1))); break;
      case "PageDown": next = new Date(d.getFullYear(), d.getMonth() + 1, Math.min(d.getDate(), daysIn(d.getFullYear(), d.getMonth() + 1))); break;
      default: return;
    }
    e.preventDefault();
    selectDate(iso(next), true);
  }

  /* ---------- 7. Inbox ---------- */
  function renderInbox() {
    var list = $("msg-list");
    list.textContent = "";
    var shown = messages.filter(function (m) { return state.status === "all" || m.status === state.status; });
    shown.sort(function (a, b) { return (b.pinned ? 1 : 0) - (a.pinned ? 1 : 0); });   // pinned first, stable otherwise
    $("msg-empty").hidden = shown.length > 0;

    shown.forEach(function (m, i) {
      var active = m.id === state.activeMsg;
      var li = el("li", "msg" + (active ? " is-active" : "") + (m.unread ? " is-unread" : ""));

      var main = el("button", "msg-main");
      main.type = "button";
      main.setAttribute("data-id", String(m.id));
      main.setAttribute("aria-pressed", active ? "true" : "false");
      main.appendChild(el("span", "mini-av av-" + (i % 5), m.from.charAt(0).toUpperCase()));
      var text = el("span", "msg-text");
      var name = el("span", "msg-from", m.from);
      if (m.unread) { name.appendChild(el("span", "unread-dot")); name.lastChild.setAttribute("aria-label", "Unread"); }
      text.appendChild(name);
      text.appendChild(el("span", "msg-body", m.text));
      main.appendChild(text);
      li.appendChild(main);

      var pin = el("button", "pin" + (m.pinned ? " is-on" : ""));
      pin.type = "button";
      pin.setAttribute("data-pin", String(m.id));
      pin.setAttribute("aria-pressed", m.pinned ? "true" : "false");
      pin.setAttribute("aria-label", (m.pinned ? "Unpin" : "Pin") + " message from " + m.from);
      pin.appendChild(icon("pin"));
      li.appendChild(pin);

      list.appendChild(li);
    });
  }

  function onInboxClick(e) {
    var pin = e.target.closest ? e.target.closest("[data-pin]") : null;
    var main = e.target.closest ? e.target.closest("[data-id]") : null;
    if (pin) {
      var id = Number(pin.getAttribute("data-pin"));
      messages.forEach(function (m) { if (m.id === id) { m.pinned = !m.pinned; } });
      renderInbox();
      var again = document.querySelector('[data-pin="' + id + '"]');
      if (again) { again.focus(); }
      emit("pin-message", { id: id });
    } else if (main) {
      var mid = Number(main.getAttribute("data-id"));
      state.activeMsg = mid;
      messages.forEach(function (m) { if (m.id === mid) { m.unread = false; } });
      renderInbox();
      var f = document.querySelector('[data-id="' + mid + '"]');
      if (f) { f.focus(); }
      emit("select-message", { id: mid });
    }
  }

  /* ---------- 8. Add-project dialog ---------- */
  function setupDialog() {
    var dlg = $("proj-dialog"), err = $("dlg-error");

    $("proj-add").addEventListener("click", function () {
      $("proj-form").reset();
      $("f-progress").value = "0";
      $("f-days").value = "14";
      err.hidden = true;
      if (typeof dlg.showModal === "function") { dlg.showModal(); } else { dlg.setAttribute("open", ""); }
      $("f-name").focus();
    });

    $("dlg-cancel").addEventListener("click", function () { dlg.close(); });

    $("proj-form").addEventListener("submit", function (e) {
      e.preventDefault();
      var name = $("f-name").value.trim();
      var progress = Number($("f-progress").value);
      var days = Number($("f-days").value);
      if (!name) { err.textContent = "Enter a project name."; err.hidden = false; $("f-name").focus(); return; }
      if (!(progress >= 0 && progress <= 100)) { err.textContent = "Progress must be between 0 and 100."; err.hidden = false; return; }
      if (!(days >= 0 && days <= 999)) { err.textContent = "Days left must be between 0 and 999."; err.hidden = false; return; }

      var p = { name: name, date: iso(new Date()), stage: $("f-stage").value.trim() || "Planning",
                progress: progress, daysLeft: Math.round(days), team: [], fav: false };
      projects[state.group].push(p);
      dlg.close();
      renderProjects();
      toast("Project added to this page. It will be saved once the backend is connected.");
      emit("add-project", { group: state.group, project: p });
    });
  }

  /* ---------- 9. Wire up ---------- */
  function init() {
    renderProfile();
    renderProjects();
    renderCalendar(false);
    renderInbox();
    setupDialog();

    $("proj-group").addEventListener("change", function (e) { state.group = e.target.value; renderProjects(); });

    $("proj-sort").addEventListener("click", function (e) {
      state.sortByDays = !state.sortByDays;
      e.currentTarget.setAttribute("aria-pressed", String(state.sortByDays));
      e.currentTarget.classList.toggle("is-on", state.sortByDays);
      renderProjects();
    });
    $("proj-fav").addEventListener("click", function (e) {
      state.favOnly = !state.favOnly;
      e.currentTarget.setAttribute("aria-pressed", String(state.favOnly));
      e.currentTarget.classList.toggle("is-on", state.favOnly);
      renderProjects();
    });

    $("cal-prev").addEventListener("click", function () { shiftMonth(-1); });
    $("cal-next").addEventListener("click", function () { shiftMonth(1); });
    $("cal-grid").addEventListener("click", function (e) {
      var b = e.target.closest ? e.target.closest(".day") : null;
      if (b) { selectDate(b.getAttribute("data-date"), true); }
    });
    $("cal-grid").addEventListener("keydown", onGridKey);

    $("msg-list").addEventListener("click", onInboxClick);
    $("status-filter").addEventListener("change", function (e) { state.status = e.target.value; renderInbox(); });

    document.querySelectorAll("[data-action]").forEach(function (b) {
      b.addEventListener("click", function () {
        var a = b.getAttribute("data-action");
        toast(a === "video" ? "Video calls will be connected to the ERP backend." : "Messaging will be connected to the ERP backend.");
        emit("contact", { action: a });
      });
    });

    // Side rail: show/hide (starts hidden on phones)
    var canvas = $("canvas"), toggle = $("rail-toggle");
    function setRail(open) {
      canvas.classList.toggle("rail-hidden", !open);
      toggle.setAttribute("aria-expanded", String(open));
    }
    setRail(window.innerWidth > 700);
    toggle.addEventListener("click", function () { setRail(canvas.classList.contains("rail-hidden")); });
  }

  /* ---------- 10. Hooks for the Spring Boot backend ---------- */
  window.BOX_OF_ART_ICT = {
    /* setProfile({ name, role, email, phone }) */
    setProfile: function (p) {
      if (!p || typeof p !== "object") { return; }
      ["name", "role", "email", "phone"].forEach(function (k) {
        if (typeof p[k] === "string" && p[k]) { profile[k] = p[k]; }
      });
      renderProfile();
    },
    /* setProjects("ongoing" | "completed" | "hold", [{ name, date: "YYYY-MM-DD", stage, progress: 0-100, daysLeft, team: ["AB"], fav }]) */
    setProjects: function (group, list) {
      if (!projects[group] || !Array.isArray(list)) { return; }
      projects[group] = list.filter(function (p) { return p && typeof p.name === "string"; });
      if (group === state.group) { renderProjects(); }
    },
    /* setEvents([{ date: "YYYY-MM-DD", type: meeting|maint|deadline|review|release|training, title }]) */
    setEvents: function (list) {
      if (!Array.isArray(list)) { return; }
      state.customEvents = list.filter(function (e) {
        return e && /^\d{4}-\d{2}-\d{2}$/.test(e.date) && TYPE_LABEL[e.type] && typeof e.title === "string";
      });
      renderCalendar(false);
    },
    /* setMessages([{ id, from, text, status: "pending"|"resolved", unread, pinned }]) */
    setMessages: function (list) {
      if (!Array.isArray(list)) { return; }
      messages = list.filter(function (m) { return m && typeof m.from === "string" && typeof m.text === "string"; });
      if (!messages.some(function (m) { return m.id === state.activeMsg; }) && messages.length) { state.activeMsg = messages[0].id; }
      renderInbox();
    },
    /* onAction(function ({ type, detail }) {...}): month-change, select-date, select-message, pin-message, add-project, contact */
    onAction: function (fn) { state.onAction = typeof fn === "function" ? fn : null; }
  };

  if (document.readyState === "loading") { document.addEventListener("DOMContentLoaded", init); }
  else { init(); }
})();