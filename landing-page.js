/* ==========================================================
   BOX OF ART ERP: Landing dashboard logic (vanilla JavaScript)

   Sections:
     1. Helpers and toast
     2. Current user (placeholder for Spring Boot)
     3. Dropdown panels (notifications, meetings, profile)
     4. Search with suggestions
     5. Calendar (month, week and day views)
     6. Public hooks for the backend

   All text is written with textContent, never innerHTML, so data
   arriving from the backend later cannot inject markup.
   No backend exists yet: the sample user, notifications, staff and
   calendar events below are demonstration data and are labelled
   "Sample" wherever they appear.
   ========================================================== */

(function () {
  "use strict";

  /* ---------- 1. Helpers and toast ---------- */

  var reduceMotion = !!(window.matchMedia &&
    window.matchMedia("(prefers-reduced-motion: reduce)").matches);

  function $(id) { return document.getElementById(id); }

  function el(tag, className, text) {
    var node = document.createElement(tag);
    if (className) { node.className = className; }
    if (text !== undefined) { node.textContent = text; }
    return node;
  }

  function pad(n) { return n < 10 ? "0" + n : String(n); }

  var toastTimer = null;
  function toast(message) {
    var box = $("toast");
    box.textContent = message;
    box.hidden = false;
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(function () { box.hidden = true; }, 4000);
  }

  /* Logo: if the official image file is missing, show a text label
     instead of a broken image icon. The image is never re-drawn. */
  function useLogoFallback() {
    $("brand-logo").hidden = true;
    $("brand-fallback").hidden = false;
  }
  $("brand-logo").addEventListener("error", useLogoFallback);
  /* The error may already have fired before this script ran */
  if ($("brand-logo").complete && $("brand-logo").naturalWidth === 0) { useLogoFallback(); }

  /* ---------- 2. Current user ---------- */

  var user = null;

  function initials(name) {
    return String(name || "").trim().split(/\s+/).filter(Boolean)
      .slice(0, 2).map(function (p) { return p.charAt(0); }).join("").toUpperCase() || "?";
  }

  function renderUser() {
    var profileWrap = $("profile-wrap");
    if (!user) {
      $("welcome").textContent = "Welcome to BOX OF ART ERP";
      if (profileWrap) { profileWrap.hidden = true; }
      return;
    }

    if (profileWrap) { profileWrap.hidden = false; }
    $("welcome").textContent = "Welcome back, " + user.name + "!";
    $("profile-name").textContent = user.name;
    $("profile-role").textContent = user.role || "";

    var avatar = $("avatar");
    avatar.textContent = "";
    if (user.photoUrl && /^(https?:\/\/|\/|data:image\/(jpeg|png|webp);base64,)/i.test(user.photoUrl)) {
      var img = new Image();
      img.src = user.photoUrl;
      img.alt = "";
      img.addEventListener("error", function () { avatar.textContent = initials(user.name); });
      avatar.appendChild(img);
    } else {
      avatar.textContent = initials(user.name);
    }
  }

  function setUser(next) {
    if (!next || typeof next.name !== "string" || !next.name.trim()) {
      user = null;
      renderUser();
      return;
    }
    user = {
      name: next.name.trim(),
      role: typeof next.role === "string" ? next.role : "",
      photoUrl: typeof next.photoUrl === "string" ? next.photoUrl : null
    };
    renderUser();
  }

  /* ---------- 3. Dropdown panels ---------- */

  var menus = [];

  function closeMenus(except, returnFocus) {
    menus.forEach(function (m) {
      if (m !== except && !m.panel.hidden) {
        m.panel.hidden = true;
        m.btn.setAttribute("aria-expanded", "false");
        if (returnFocus) { m.btn.focus(); }
      }
    });
  }

  function addMenu(btnId, panelId) {
    var menu = { btn: $(btnId), panel: $(panelId) };
    menu.btn.addEventListener("click", function () {
      var willOpen = menu.panel.hidden;
      closeMenus(menu, false);
      closeSuggestions();
      menu.panel.hidden = !willOpen;
      menu.btn.setAttribute("aria-expanded", String(willOpen));
    });
    menus.push(menu);
  }

  addMenu("notif-btn", "notif-panel");
  addMenu("meet-btn", "meet-panel");
  addMenu("profile-btn", "profile-panel");

  /* composedPath() is used because a click can remove its own target
     (the notification list re-renders), and a removed node would
     otherwise look like a click outside the panel. */
  function clickedInside(e, node) {
    return e.composedPath().indexOf(node) !== -1;
  }

  document.addEventListener("click", function (e) {
    menus.forEach(function (m) {
      if (!m.panel.hidden && !clickedInside(e, m.btn.parentNode)) {
        m.panel.hidden = true;
        m.btn.setAttribute("aria-expanded", "false");
      }
    });
  });

  document.addEventListener("keydown", function (e) {
    if (e.key !== "Escape") { return; }
    var open = menus.some(function (m) { return !m.panel.hidden; });
    if (open) { closeMenus(null, true); }
  });

  /* --- notifications --- */

  var notifications = [
    { id: "n1", text: "Leave request awaiting your approval", time: "10 minutes ago", read: false },
    { id: "n2", text: "Board meeting agenda has been uploaded", time: "1 hour ago", read: false },
    { id: "n3", text: "A visitor checked in at Reception", time: "Yesterday", read: true }
  ];
  var notificationsAreSample = true;

  function renderNotifications() {
    var list = $("notif-list");
    list.textContent = "";
    var unread = notifications.filter(function (n) { return !n.read; }).length;

    var badge = $("notif-badge");
    badge.hidden = unread === 0;
    badge.textContent = unread > 9 ? "9+" : String(unread);
    $("notif-btn").setAttribute("aria-label",
      unread ? "Notifications, " + unread + " unread" : "Notifications");
    $("notif-readall").hidden = unread === 0;
    $("notif-note").textContent = notificationsAreSample ? "Sample notifications for demonstration." : "";
    $("notif-note").hidden = !notificationsAreSample;

    if (!notifications.length) {
      list.appendChild(el("li", "notif-empty", "You have no notifications."));
      return;
    }

    notifications.forEach(function (n) {
      var li = el("li");
      var b = el("button", "notif-item" + (n.read ? "" : " is-unread"));
      b.type = "button";
      b.appendChild(el("span", "notif-dot"));
      var body = el("span");
      body.appendChild(el("span", "notif-text", n.text));
      body.appendChild(el("span", "notif-time", n.time || ""));
      b.appendChild(body);
      b.addEventListener("click", function () {
        n.read = true;
        renderNotifications();
        if (typeof api.onNotificationClick === "function") { api.onNotificationClick(n); }
      });
      li.appendChild(b);
      list.appendChild(li);
    });
  }

  $("notif-readall").addEventListener("click", function () {
    notifications.forEach(function (n) { n.read = true; });
    renderNotifications();
  });

  /* --- meetings (placeholder; the backend or a video service plugs in here) --- */

  function meetingAction(action, code) {
    if (typeof api.onMeetingAction === "function") {
      api.onMeetingAction(action, code);
    } else {
      toast("Video meetings are not connected yet.");
    }
    closeMenus(null, false);
  }

  Array.prototype.forEach.call(document.querySelectorAll("[data-meeting]"), function (b) {
    b.addEventListener("click", function () { meetingAction(b.getAttribute("data-meeting")); });
  });

  $("meet-join").addEventListener("submit", function (e) {
    e.preventDefault();
    var code = $("meet-code").value.trim();
    if (!code) { $("meet-code").focus(); return; }
    meetingAction("join", code);
    $("meet-code").value = "";
  });

  /* --- profile menu --- */

  Array.prototype.forEach.call(document.querySelectorAll("[data-profile]"), function (b) {
    b.addEventListener("click", function () {
      var action = b.getAttribute("data-profile");
      closeMenus(null, false);

      if (typeof api.onProfileAction === "function") {
        api.onProfileAction(action);
      } else if (action === "signout" && window.BOX_OF_ART_AUTH && typeof window.BOX_OF_ART_AUTH.signOut === "function") {
        window.BOX_OF_ART_AUTH.signOut();
      } else {
        toast("This option is not connected yet.");
      }
    });
  });

  /* ---------- 4. Search with suggestions ---------- */

  var searchInput = $("search-input");
  var searchList = $("search-list");
  var suggestions = [];
  var activeIndex = -1;

  function departmentItems() {
    return Array.prototype.map.call(document.querySelectorAll("[data-department]"), function (a) {
      var name = a.querySelector(".dept-name").textContent.trim();
      return { name: name, deptName: name, href: a.getAttribute("href") };
    });
  }

  /* Staff come from js/staff-data.js: placeholder names only */
  function staffItems() {
    var all = window.BOX_OF_ART_DEPARTMENTS || {};
    var out = [];
    Object.keys(all).forEach(function (slug) {
      var deptName = all[slug].name;
      var card = document.querySelector('[data-department="' + slug + '"]');
      var href = card ? card.getAttribute("href") : "/auth/login?dept=" + encodeURIComponent(deptName);
      (all[slug].staff || []).forEach(function (p) {
        out.push({ name: p.name, position: p.position, dept: deptName,
                   deptName: deptName, href: href, hasCard: !!card });
      });
    });
    return out;
  }

  function matchesTokens(text, query) {
    var hay = text.toLowerCase();
    return query.toLowerCase().split(/\s+/).filter(Boolean).every(function (t) {
      return hay.indexOf(t) !== -1;
    });
  }

  function closeSuggestions() {
    searchList.hidden = true;
    searchList.textContent = "";
    suggestions = [];
    activeIndex = -1;
    searchInput.setAttribute("aria-expanded", "false");
    searchInput.removeAttribute("aria-activedescendant");
  }

  function setActive(i) {
    var items = searchList.querySelectorAll("[role=option]");
    if (!items.length) { return; }
    activeIndex = (i + items.length) % items.length;
    Array.prototype.forEach.call(items, function (node, idx) {
      node.setAttribute("aria-selected", String(idx === activeIndex));
    });
    searchInput.setAttribute("aria-activedescendant", items[activeIndex].id);
    items[activeIndex].scrollIntoView({ block: "nearest" });
  }

  function choose(item) {
    closeSuggestions();
    if (item.kind === "activity") {
      searchInput.value = "";
      selectDate(parseYmd(item.date), true);
      $("calendar").scrollIntoView({ behavior: reduceMotion ? "auto" : "smooth", block: "start" });
    } else if ((item.kind === "department" || item.kind === "staff") && deptModal) {
      if (isAuthenticatedForDepartment(item.deptName)) {
        window.location.href = item.href;
      } else {
        openDeptLoginModal(item.deptName);
      }
    } else {
      window.location.href = item.href;
    }
  }

  function addGroup(title, items) {
    if (!items.length) { return; }
    var header = el("li", "sugg-group", title);
    header.setAttribute("role", "presentation");
    searchList.appendChild(header);

    items.forEach(function (item) {
      var li = el("li", "sugg-item");
      li.setAttribute("role", "option");
      li.id = "sugg-" + suggestions.length;
      li.setAttribute("aria-selected", "false");

      var main = el("span", "sugg-main", item.label);
      if (item.sub) { main.appendChild(el("span", "sugg-sub", item.sub)); }
      li.appendChild(main);
      if (item.sample) { li.appendChild(el("span", "sample-tag", "Sample")); }

      li.addEventListener("mousedown", function (e) { e.preventDefault(); });
      li.addEventListener("click", function () { choose(item); });
      searchList.appendChild(li);
      suggestions.push(item);
    });
  }

  function updateSuggestions() {
    var q = searchInput.value.trim();
    if (!q) { closeSuggestions(); return; }

    searchList.textContent = "";
    suggestions = [];
    activeIndex = -1;

    var depts = departmentItems()
      .filter(function (d) { return matchesTokens(d.name, q); })
      .slice(0, 5)
      .map(function (d) { return { kind: "department", label: d.name, deptName: d.deptName, href: d.href }; });

    var staff = staffItems()
      .filter(function (p) { return matchesTokens(p.name + " " + p.position + " " + p.dept, q); })
      .slice(0, 4)
      .map(function (p) {
        return { kind: "staff", label: p.name, sub: p.position + " · " + p.dept, deptName: p.deptName, href: p.href, sample: true };
      });

    var acts = events
      .filter(function (ev) { return matchesTokens(ev.title, q); })
      .slice(0, 3)
      .map(function (ev) {
        var d = parseYmd(ev.date);
        return { kind: "activity", label: ev.title, sub: d.getDate() + " " + MONTHS[d.getMonth()] + " " + d.getFullYear(),
                 date: ev.date, sample: ev.sample === true };
      });

    addGroup("Departments", depts);
    addGroup("Staff", staff);
    addGroup("Activities", acts);

    if (!suggestions.length) {
      var none = el("li", "sugg-empty", "No matches for “" + q + "”.");
      none.setAttribute("role", "presentation");
      searchList.appendChild(none);
    }

    searchList.hidden = false;
    searchInput.setAttribute("aria-expanded", "true");
  }

  searchInput.addEventListener("input", function () { closeMenus(null, false); updateSuggestions(); });
  searchInput.addEventListener("focus", function () { if (searchInput.value.trim()) { updateSuggestions(); } });

  searchInput.addEventListener("keydown", function (e) {
    if (e.key === "ArrowDown") {
      e.preventDefault();
      if (searchList.hidden) { updateSuggestions(); }
      setActive(activeIndex + 1);
    } else if (e.key === "ArrowUp") {
      e.preventDefault();
      setActive(activeIndex <= 0 ? -1 : activeIndex - 1);
    } else if (e.key === "Enter") {
      if (activeIndex >= 0 && suggestions[activeIndex]) {
        e.preventDefault();
        choose(suggestions[activeIndex]);
      } else if (suggestions.length) {
        e.preventDefault();
        choose(suggestions[0]);
      }
    } else if (e.key === "Escape") {
      if (!searchList.hidden) { e.stopPropagation(); closeSuggestions(); }
    }
  });

  document.addEventListener("click", function (e) {
    if (!clickedInside(e, searchInput.parentNode)) { closeSuggestions(); }
  });

  /* ---------- 5. Calendar ----------
     One module, three views:
       month: Monday-first date grid (6 rows)
       week:  time grid, Monday to Sunday
       day:   time grid, one day
     The selected date is the anchor: the week and day views show the
     week/day that contains it. */

  var DEFAULT_VIEW = "week";   /* "month", "week" or "day" */
  var HOUR_PX = 64;            /* height of one hour in the time grid */
  var DAY_START = 6;           /* grid starts at least at 06:00 ... */
  var DAY_END = 20;            /* ... and ends at least at 20:00 (grows to fit events) */

  var MONTHS = ["January", "February", "March", "April", "May", "June", "July",
                "August", "September", "October", "November", "December"];
  var DAYS = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"];
  var TYPE_LABELS = { meeting: "Meeting", appointment: "Appointment", task: "Task",
                      deadline: "Deadline", event: "Event" };
  var MIN_YEAR = 2000;
  var MAX_YEAR = 2100;

  var today = new Date();
  today = new Date(today.getFullYear(), today.getMonth(), today.getDate());

  var mode = DEFAULT_VIEW;
  /* A 7-day grid is too cramped on a phone: start on the day view there
     (the Week button is still one tap away) */
  if (mode === "week" && window.matchMedia && window.matchMedia("(max-width: 599px)").matches) {
    mode = "day";
  }
  var view = { year: today.getFullYear(), month: today.getMonth() };
  var selected = today;
  var focused = today;
  var needScroll = true;
  var lastRangeKey = null;

  /* Events: { date: "YYYY-MM-DD", title, type, sample?,
               start?: "HH:MM", end?: "HH:MM",       (no start = all day)
               tags?: [string], reminder?: string,
               attendees?: [{ name }] }
     type is meeting | appointment | task | deadline | event.
     The backend replaces this through window.BOX_OF_ART_LANDING.setEvents(). */
  var events = [];
  var eventsByDate = {};

  function ymd(d) { return d.getFullYear() + "-" + pad(d.getMonth() + 1) + "-" + pad(d.getDate()); }

  function parseYmd(s) {
    var p = String(s).split("-");
    return new Date(parseInt(p[0], 10), parseInt(p[1], 10) - 1, parseInt(p[2], 10));
  }

  function sameDay(a, b) {
    return a.getFullYear() === b.getFullYear() && a.getMonth() === b.getMonth() && a.getDate() === b.getDate();
  }

  function shiftDate(d, days) {
    return new Date(d.getFullYear(), d.getMonth(), d.getDate() + days);
  }

  function daysIn(year, month) { return new Date(year, month + 1, 0).getDate(); }

  /* Monday = 0 ... Sunday = 6 */
  function weekdayIndex(d) { return (d.getDay() + 6) % 7; }

  function weekDates(d) {
    var start = shiftDate(d, -weekdayIndex(d));
    var out = [];
    for (var i = 0; i < 7; i++) { out.push(shiftDate(start, i)); }
    return out;
  }

  function longDate(d) {
    return DAYS[weekdayIndex(d)] + ", " + d.getDate() + " " + MONTHS[d.getMonth()] + " " + d.getFullYear();
  }

  function outOfRange(d) { return d.getFullYear() < MIN_YEAR || d.getFullYear() > MAX_YEAR; }

  /* ----- time helpers ----- */

  function parseHM(s) {
    var m = /^(\d{1,2}):(\d{2})$/.exec(String(s || ""));
    if (!m) { return null; }
    var h = parseInt(m[1], 10);
    var mi = parseInt(m[2], 10);
    return h > 23 || mi > 59 ? null : h * 60 + mi;
  }

  function fmtHM(min) { return Math.floor(min / 60) + ":" + pad(min % 60); }

  function hourLabel(h) {
    if (h === 0 || h === 24) { return "12 am"; }
    if (h < 12) { return h + " am"; }
    return (h === 12 ? 12 : h - 12) + " pm";
  }

  /* Minutes since midnight, or null for an all-day event */
  function timeInfo(ev) {
    var s = parseHM(ev.start);
    if (s === null) { return null; }
    var e = parseHM(ev.end);
    if (e === null || e <= s) { e = Math.min(s + 60, 24 * 60); }
    return { s: s, e: e };
  }

  function gmtLabel() {
    var off = -new Date().getTimezoneOffset();
    var sign = off >= 0 ? "+" : "-";
    off = Math.abs(off);
    var h = Math.floor(off / 60);
    var m = off % 60;
    return "GMT" + sign + h + (m ? ":" + pad(m) : "");
  }

  /* ----- sample data (clearly labelled; the backend replaces it) ----- */

  var SAMPLE_PEOPLE = [{ name: "Jane Mwende" }, { name: "Peter Otieno" },
                       { name: "Amina Hassan" }, { name: "Brian Kiptoo" }];

  function sampleEvents() {
    var y = today.getFullYear();
    var m = today.getMonth();
    var mon = shiftDate(today, -weekdayIndex(today));
    function at(offset) { return ymd(shiftDate(mon, offset)); }
    function ev(date, start, end, title, type, extra) {
      var o = { date: date, start: start, end: end, title: title, type: type, sample: true };
      if (extra) { Object.keys(extra).forEach(function (k) { o[k] = extra[k]; }); }
      return o;
    }
    var P = SAMPLE_PEOPLE;

    return [
      /* Month-view examples (all day unless a time is given) */
      ev(ymd(new Date(y, m, 12)), "10:00", "11:30", "Department heads meeting", "meeting", { attendees: P.slice(0, 3), reminder: "15 minutes before" }),
      ev(ymd(new Date(y, m, 12)), "11:00", "11:45", "Visitor appointment at Reception", "appointment"),
      ev(ymd(new Date(y, m, 18)), null, null, "Board papers deadline", "deadline", { tags: ["Board"] }),
      ev(ymd(new Date(y, m, 25)), null, null, "Staff training day", "event"),

      /* The current week, so the week and day views have something to show */
      ev(at(0), "08:00", "09:00", "Weekly planning", "meeting", { attendees: P.slice(0, 2) }),
      ev(at(0), "09:30", "10:15", "Reception briefing", "meeting"),
      ev(at(0), "11:00", "12:30", "Procurement review", "task", { tags: ["Corporate Services"] }),
      ev(at(1), "09:00", "11:00", "Fund committee", "meeting", { attendees: P, tags: ["Fund Management"], reminder: "30 minutes before" }),
      ev(at(1), "10:00", "10:45", "Visitor appointment", "appointment"),
      ev(at(1), "14:00", "15:30", "Audit follow-up", "task"),
      ev(at(2), "08:30", "10:30", "HR induction", "event", { attendees: P.slice(1, 4) }),
      ev(at(2), "09:00", "09:45", "Legal review", "meeting"),
      ev(at(2), "13:00", "14:30", "Board papers review", "task", { tags: ["Board"] }),
      ev(at(2), "15:00", "16:00", "Marketing sync", "meeting", { attendees: P.slice(0, 2) }),
      ev(at(3), "09:00", "12:00", "Staff training", "event"),
      ev(at(3), "10:30", "12:00", "Research workshop", "meeting", { attendees: P.slice(2, 4) }),
      ev(at(3), "16:00", "16:30", "Quarterly report due", "deadline"),
      ev(at(4), null, null, "Quarter-end close", "deadline"),
      ev(at(4), "09:30", "11:00", "Department heads meeting", "meeting", { attendees: P, reminder: "15 minutes before" }),
      ev(at(4), "12:00", "13:00", "Benefits clinic", "appointment"),
      ev(at(4), "15:30", "16:30", "Weekly wrap-up", "meeting"),
      ev(at(5), "09:00", "12:00", "Community outreach", "event", { attendees: P.slice(0, 3) })
    ];
  }

  function indexEvents() {
    eventsByDate = {};
    events.forEach(function (ev, i) {
      ev._id = "ev" + i;
      (eventsByDate[ev.date] = eventsByDate[ev.date] || []).push(ev);
    });
  }

  function eventSummary(list) {
    return list.map(function (ev) { return ev.title; }).join("; ");
  }

  /* ----- state changes ----- */

  function visibleRange() {
    if (mode === "month") {
      var first = new Date(view.year, view.month, 1);
      var start = shiftDate(first, -weekdayIndex(first));
      return [start, shiftDate(start, 41)];
    }
    if (mode === "week") {
      var w = weekDates(selected);
      return [w[0], w[6]];
    }
    return [selected, selected];
  }

  function notifyRange() {
    var r = visibleRange();
    var key = ymd(r[0]) + "|" + ymd(r[1]);
    var changed = lastRangeKey !== null && key !== lastRangeKey;
    lastRangeKey = key;
    if (changed && typeof api.onRangeChange === "function") {
      api.onRangeChange(ymd(r[0]), ymd(r[1]), mode);
    }
  }

  function setView(year, month) {
    var d = new Date(year, month, 1);
    var y = d.getFullYear();
    var m = d.getMonth();
    if (y < MIN_YEAR) { y = MIN_YEAR; m = 0; }
    if (y > MAX_YEAR) { y = MAX_YEAR; m = 11; }
    view.year = y;
    view.month = m;
    renderCalendar();
  }

  /* Week and day views: move the anchor date */
  function moveSelected(days) {
    var d = shiftDate(selected, days);
    if (outOfRange(d)) { return; }
    selected = d;
    focused = d;
    view.year = d.getFullYear();
    view.month = d.getMonth();
    renderCalendar();
  }

  function selectDate(d, forceView) {
    selected = d;
    focused = d;
    var changed = d.getFullYear() !== view.year || d.getMonth() !== view.month;
    if (mode !== "month" || forceView || changed) {
      view.year = d.getFullYear();
      view.month = d.getMonth();
    }
    renderCalendar();
  }

  function goToday() {
    selected = today;
    focused = today;
    view.year = today.getFullYear();
    view.month = today.getMonth();
    needScroll = true;
    renderCalendar();
  }

  function setMode(next) {
    if (next === mode) { return; }
    if (next !== "month" && mode === "month") {
      /* Leaving the month grid: the anchor must be inside the month shown */
      if (selected.getFullYear() !== view.year || selected.getMonth() !== view.month) {
        selected = sameDay(today, today) && today.getFullYear() === view.year && today.getMonth() === view.month
          ? today : new Date(view.year, view.month, 1);
        focused = selected;
      }
    }
    mode = next;
    view.year = selected.getFullYear();
    view.month = selected.getMonth();
    needScroll = true;
    renderCalendar();
  }

  /* ----- controls ----- */

  function buildSelects() {
    var monthSel = $("cal-month");
    var yearSel = $("cal-year");
    MONTHS.forEach(function (name, i) {
      var o = el("option", null, name);
      o.value = String(i);
      monthSel.appendChild(o);
    });
    for (var y = MIN_YEAR; y <= MAX_YEAR; y++) {
      var o2 = el("option", null, String(y));
      o2.value = String(y);
      yearSel.appendChild(o2);
    }
  }

  function setMonthYear(y, m) {
    if (mode === "month") { setView(y, m); return; }
    var day = Math.min(selected.getDate(), daysIn(y, m));
    selected = new Date(y, m, day);
    focused = selected;
    setView(y, m);
  }

  function renderControls() {
    $("cal-month").value = String(view.month);
    $("cal-year").value = String(view.year);

    Array.prototype.forEach.call(document.querySelectorAll("[data-view]"), function (b) {
      b.setAttribute("aria-pressed", String(b.getAttribute("data-view") === mode));
    });

    var step = mode === "month" ? 0 : (mode === "week" ? 7 : 1);
    var prevBlocked, nextBlocked;
    if (mode === "month") {
      prevBlocked = view.year === MIN_YEAR && view.month === 0;
      nextBlocked = view.year === MAX_YEAR && view.month === 11;
    } else {
      prevBlocked = outOfRange(shiftDate(selected, -step));
      nextBlocked = outOfRange(shiftDate(selected, step));
    }
    $("cal-prev").disabled = prevBlocked;
    $("cal-next").disabled = nextBlocked;

    var unit = mode === "month" ? "month" : (mode === "week" ? "week" : "day");
    $("cal-prev").setAttribute("aria-label", "Previous " + unit);
    $("cal-next").setAttribute("aria-label", "Next " + unit);
  }

  $("cal-prev").addEventListener("click", function () {
    if (mode === "month") { setView(view.year, view.month - 1); }
    else { moveSelected(mode === "week" ? -7 : -1); }
  });
  $("cal-next").addEventListener("click", function () {
    if (mode === "month") { setView(view.year, view.month + 1); }
    else { moveSelected(mode === "week" ? 7 : 1); }
  });
  $("cal-month").addEventListener("change", function () { setMonthYear(view.year, parseInt(this.value, 10)); });
  $("cal-year").addEventListener("change", function () { setMonthYear(parseInt(this.value, 10), view.month); });
  $("cal-today").addEventListener("click", goToday);
  $("cal-join").addEventListener("click", function () { meetingAction("join"); });

  Array.prototype.forEach.call(document.querySelectorAll("[data-view]"), function (b) {
    b.addEventListener("click", function () { setMode(b.getAttribute("data-view")); });
  });

  /* ----- month view ----- */

  function renderMonth() {
    $("cal-grid").setAttribute("aria-label", "Calendar, " + MONTHS[view.month] + " " + view.year);

    var first = new Date(view.year, view.month, 1);
    var offset = weekdayIndex(first);

    /* Which date is reachable by keyboard: the focus date if visible,
       otherwise the selected date, otherwise the 1st */
    var tabDate = null;
    var candidates = [focused, selected, first];
    for (var c = 0; c < candidates.length; c++) {
      if (candidates[c].getFullYear() === view.year && candidates[c].getMonth() === view.month) {
        tabDate = candidates[c];
        break;
      }
    }

    var body = $("cal-body");
    body.textContent = "";

    /* Always 6 rows (42 cells) so the grid never changes height */
    for (var r = 0; r < 6; r++) {
      var row = el("div", "cal-row");
      row.setAttribute("role", "row");

      for (var col = 0; col < 7; col++) {
        var d = new Date(view.year, view.month, 1 - offset + r * 7 + col);
        var dayEvents = eventsByDate[ymd(d)] || [];

        var cls = "cal-cell";
        if (d.getMonth() !== view.month) { cls += " is-outside"; }
        if (col === 5) { cls += " is-sat"; }
        if (col === 6) { cls += " is-sun"; }
        if (sameDay(d, today)) { cls += " is-today"; }
        var isSel = sameDay(d, selected);
        if (isSel) { cls += " is-selected"; }

        var cell = el("div", cls);
        cell.setAttribute("role", "gridcell");
        cell.setAttribute("aria-selected", String(isSel));

        var btn = el("button", "cal-day");
        btn.type = "button";
        btn.setAttribute("data-date", ymd(d));
        btn.tabIndex = tabDate && sameDay(d, tabDate) ? 0 : -1;

        var label = longDate(d);
        if (sameDay(d, today)) { label += ", today"; }
        if (dayEvents.length) {
          label += ", " + dayEvents.length + (dayEvents.length === 1 ? " event: " : " events: ") + eventSummary(dayEvents);
        }
        btn.setAttribute("aria-label", label);

        btn.appendChild(el("span", "cal-num", String(d.getDate())));

        var dots = el("span", "cal-dots");
        dots.setAttribute("aria-hidden", "true");
        dayEvents.slice(0, 3).forEach(function (ev) {
          var dot = el("span", "cal-dot");
          dot.setAttribute("data-type", ev.type || "event");
          dots.appendChild(dot);
        });
        if (dayEvents.length > 3) { dots.appendChild(el("span", "cal-more", "+" + (dayEvents.length - 3))); }
        btn.appendChild(dots);

        cell.appendChild(btn);
        row.appendChild(cell);
      }
      body.appendChild(row);
    }
  }

  /* Choosing a date (including grey dates from the neighbouring month) */
  $("cal-body").addEventListener("click", function (e) {
    var btn = e.target.closest("[data-date]");
    if (!btn) { return; }
    var d = parseYmd(btn.getAttribute("data-date"));
    selectDate(d, false);
    var again = document.querySelector('#cal-body [data-date="' + ymd(d) + '"]');
    if (again) { again.focus(); }
  });

  function focusDay(d) {
    focused = d;
    if (d.getFullYear() !== view.year || d.getMonth() !== view.month) {
      setView(d.getFullYear(), d.getMonth());
    } else {
      renderCalendar();
    }
    var btn = document.querySelector('#cal-body [data-date="' + ymd(d) + '"]');
    if (btn) { btn.focus(); }
  }

  /* Keyboard: arrows move by day or week, PageUp/PageDown by month (Shift: year) */
  $("cal-body").addEventListener("keydown", function (e) {
    var btn = e.target.closest("[data-date]");
    if (!btn) { return; }
    var d = parseYmd(btn.getAttribute("data-date"));
    var next = null;

    function clampedMonthMove(dy, dm) {
      var t = new Date(d.getFullYear() + dy, d.getMonth() + dm, 1);
      return new Date(t.getFullYear(), t.getMonth(), Math.min(d.getDate(), daysIn(t.getFullYear(), t.getMonth())));
    }

    switch (e.key) {
      case "ArrowLeft":  next = shiftDate(d, -1); break;
      case "ArrowRight": next = shiftDate(d, 1); break;
      case "ArrowUp":    next = shiftDate(d, -7); break;
      case "ArrowDown":  next = shiftDate(d, 7); break;
      case "Home":       next = shiftDate(d, -weekdayIndex(d)); break;
      case "End":        next = shiftDate(d, 6 - weekdayIndex(d)); break;
      case "PageUp":     next = e.shiftKey ? clampedMonthMove(-1, 0) : clampedMonthMove(0, -1); break;
      case "PageDown":   next = e.shiftKey ? clampedMonthMove(1, 0) : clampedMonthMove(0, 1); break;
      default: return;
    }

    e.preventDefault();
    if (outOfRange(next)) { return; }
    focusDay(next);
  });

  /* ----- week and day views (time grid) ----- */

  /* Side-by-side lanes for events that overlap in time */
  function assignLanes(items) {
    items.sort(function (a, b) { return a.s - b.s || b.e - a.e; });
    var cluster = [];
    var laneEnds = [];
    var clusterEnd = -1;

    function flush() {
      cluster.forEach(function (it) { it.lanes = laneEnds.length; });
      cluster = [];
      laneEnds = [];
    }

    items.forEach(function (it) {
      if (cluster.length && it.s >= clusterEnd) { flush(); }
      var lane = 0;
      while (lane < laneEnds.length && laneEnds[lane] > it.s) { lane++; }
      laneEnds[lane] = it.e;
      it.lane = lane;
      clusterEnd = cluster.length ? Math.max(clusterEnd, it.e) : it.e;
      cluster.push(it);
    });
    flush();
  }

  function miniAvatars(list) {
    var box = el("span", "ev-people");
    box.setAttribute("aria-hidden", "true");
    list.slice(0, 3).forEach(function (p) { box.appendChild(el("span", "mini-av", initials(p.name))); });
    return box;
  }

  function eventLabel(ev, t) {
    var when = t ? fmtHM(t.s) + " to " + fmtHM(t.e) : "all day";
    return ev.title + ", " + (TYPE_LABELS[ev.type] || "Event") + ", " +
      longDate(parseYmd(ev.date)) + ", " + when;
  }

  function eventButton(ev, t, compact) {
    var b = el("button", "ev" + (compact ? " ev-chip" : ""));
    b.type = "button";
    b.setAttribute("data-type", ev.type || "meeting");
    b.setAttribute("data-ev-id", ev._id);
    b.setAttribute("aria-label", eventLabel(ev, t));
    b.title = ev.title + (t ? " (" + fmtHM(t.s) + " \u2013 " + fmtHM(t.e) + ")" : "");
    b.appendChild(el("span", "ev-title", ev.title));
    if (t && !compact) { b.appendChild(el("span", "ev-time", fmtHM(t.s) + " – " + fmtHM(t.e))); }
    if (!compact && ev.attendees && ev.attendees.length) { b.appendChild(miniAvatars(ev.attendees)); }
    b.addEventListener("click", function (e) { e.stopPropagation(); openPop(ev, b); });
    return b;
  }

  function renderTime() {
    var days = mode === "day" ? [selected] : weekDates(selected);
    var root = $("tg");
    root.textContent = "";
    root.style.setProperty("--cols", String(days.length));
    root.style.setProperty("--hour", HOUR_PX + "px");

    $("tg-scroll").setAttribute("aria-label", mode === "day"
      ? "Day view, " + longDate(selected)
      : "Week view, " + longDate(days[0]) + " to " + longDate(days[6]));

    /* Sort each day's events into timed and all-day */
    var perDay = days.map(function (d) {
      var timed = [];
      var all = [];
      (eventsByDate[ymd(d)] || []).forEach(function (ev) {
        var t = timeInfo(ev);
        if (t) { timed.push({ ev: ev, s: t.s, e: t.e }); } else { all.push(ev); }
      });
      assignLanes(timed);
      return { d: d, timed: timed, all: all };
    });

    /* Grid range grows if an event falls outside the default hours */
    var minH = DAY_START;
    var maxH = DAY_END;
    perDay.forEach(function (pd) {
      pd.timed.forEach(function (it) {
        minH = Math.min(minH, Math.floor(it.s / 60));
        maxH = Math.max(maxH, Math.ceil(it.e / 60));
      });
    });
    var span = (maxH - minH) * HOUR_PX;

    /* Header: timezone corner and one button per day */
    var header = el("div", "tg-header");
    header.appendChild(el("div", "tg-corner", gmtLabel()));
    perDay.forEach(function (pd) {
      var d = pd.d;
      var wi = weekdayIndex(d);
      var cls = "tg-day";
      if (wi === 5) { cls += " is-sat"; }
      if (wi === 6) { cls += " is-sun"; }
      if (sameDay(d, today)) { cls += " is-today"; }
      var isSel = sameDay(d, selected);
      if (isSel) { cls += " is-selected"; }

      var b = el("button", cls);
      b.type = "button";
      b.setAttribute("data-date", ymd(d));
      b.setAttribute("aria-pressed", String(isSel));
      b.setAttribute("aria-label", longDate(d) + (sameDay(d, today) ? ", today" : ""));
      b.appendChild(el("span", "tg-dow", DAYS[wi].slice(0, 3)));
      b.appendChild(el("span", "tg-date", String(d.getDate())));
      b.addEventListener("click", function () { selectDate(d, false); });
      header.appendChild(b);
    });
    root.appendChild(header);

    /* All-day row (only when needed) */
    if (perDay.some(function (pd) { return pd.all.length; })) {
      var allRow = el("div", "tg-allday");
      allRow.appendChild(el("div", "tg-allday-label", "all day"));
      perDay.forEach(function (pd) {
        var cell = el("div", "tg-allday-cell");
        pd.all.forEach(function (ev) { cell.appendChild(eventButton(ev, null, true)); });
        allRow.appendChild(cell);
      });
      root.appendChild(allRow);
    }

    /* Body: hour labels and one column per day */
    var body = el("div", "tg-body");
    var gutter = el("div", "tg-gutter");
    gutter.style.height = span + "px";
    for (var h = minH; h < maxH; h++) {
      var lbl = el("span", "tg-hour", hourLabel(h));
      lbl.style.top = (h - minH) * HOUR_PX + "px";
      if (h === minH) { lbl.style.transform = "translateY(-2px)"; }
      gutter.appendChild(lbl);
    }
    body.appendChild(gutter);

    perDay.forEach(function (pd) {
      var wi = weekdayIndex(pd.d);
      var col = el("div", "tg-col" + (wi === 5 ? " is-sat" : ""));
      col.style.height = span + "px";
      col.setAttribute("data-date", ymd(pd.d));

      pd.timed.forEach(function (it) {
        var b = eventButton(it.ev, { s: it.s, e: it.e }, false);
        b.setAttribute("data-lanes", String(Math.min(it.lanes, 4)));
        var top = (it.s - minH * 60) / 60 * HOUR_PX;
        var height = Math.max((it.e - it.s) / 60 * HOUR_PX, 28);
        var widthPct = 100 / it.lanes;
        b.style.top = top + 1 + "px";
        b.style.height = height - 2 + "px";
        b.style.left = "calc(" + (it.lane * widthPct) + "% + 3px)";
        b.style.width = "calc(" + widthPct + "% - 6px)";
        col.appendChild(b);
      });
      body.appendChild(col);
    });
    root.appendChild(body);

    root.setAttribute("data-min-hour", String(minH));
    updateNowLine();

    /* Start the view at 08:00 (or the first hour shown) */
    if (needScroll) {
      $("tg-scroll").scrollTop = Math.max(0, (8 - minH) * HOUR_PX);
      $("tg-scroll").scrollLeft = 0;
      needScroll = false;
    }
  }

  /* Red line at the current time, in today's column */
  function updateNowLine() {
    var old = document.querySelector(".tg-now");
    if (old) { old.remove(); }
    var root = $("tg");
    var minH = parseInt(root.getAttribute("data-min-hour"), 10);
    if (mode === "month" || isNaN(minH)) { return; }

    var col = root.querySelector('.tg-col[data-date="' + ymd(new Date()) + '"]');
    if (!col) { return; }
    var now = new Date();
    var minutes = now.getHours() * 60 + now.getMinutes();
    var offset = (minutes - minH * 60) / 60 * HOUR_PX;
    if (offset < 0 || offset > col.offsetHeight) { return; }
    var line = el("div", "tg-now");
    line.style.top = offset + "px";
    line.setAttribute("aria-hidden", "true");
    col.appendChild(line);
  }

  window.setInterval(updateNowLine, 60000);

  /* ----- event details card ----- */

  var pop = $("ev-pop");
  var popEventId = null;

  var ICON_CLOCK = "M12 7v5l3 2M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0z";
  var ICON_BELL = "M6 9a6 6 0 0 1 12 0c0 6 2.5 7.5 2.5 7.5h-17S6 15 6 9zM10 20a2.2 2.2 0 0 0 4 0";
  var ICON_PEOPLE = "M16 19v-1.5a3.5 3.5 0 0 0-3.5-3.5h-3A3.5 3.5 0 0 0 6 17.5V19M11 11a3 3 0 1 0 0-6 3 3 0 0 0 0 6z";

  function iconRow(path, node) {
    var row = el("div", "pop-row");
    var svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    svg.setAttribute("viewBox", "0 0 24 24");
    svg.setAttribute("width", "18");
    svg.setAttribute("height", "18");
    svg.setAttribute("fill", "none");
    svg.setAttribute("stroke", "currentColor");
    svg.setAttribute("stroke-width", "1.8");
    svg.setAttribute("stroke-linecap", "round");
    svg.setAttribute("stroke-linejoin", "round");
    svg.setAttribute("aria-hidden", "true");
    var p = document.createElementNS("http://www.w3.org/2000/svg", "path");
    p.setAttribute("d", path);
    svg.appendChild(p);
    row.appendChild(svg);
    row.appendChild(node);
    return row;
  }

  function closePop(returnFocus) {
    if (pop.hidden) { return; }
    pop.hidden = true;
    var id = popEventId;
    popEventId = null;
    if (returnFocus && id) {
      var btn = document.querySelector('[data-ev-id="' + id + '"]');
      if (btn) { btn.focus(); }
    }
  }

  function positionPop(anchor) {
    if (window.matchMedia("(max-width: 599px)").matches) {
      pop.style.left = "";
      pop.style.top = "";
      return;
    }
    var card = $("cal-card").getBoundingClientRect();
    var a = anchor.getBoundingClientRect();
    var w = pop.offsetWidth;
    var h = pop.offsetHeight;
    var left = a.right - card.left + 10;
    if (left + w > card.width - 8) { left = a.left - card.left - w - 10; }
    left = Math.max(8, Math.min(left, card.width - w - 8));
    var top = Math.max(8, Math.min(a.top - card.top, card.height - h - 8));
    pop.style.left = left + "px";
    pop.style.top = top + "px";
  }

  function openPop(ev, anchor) {
    var t = timeInfo(ev);
    pop.textContent = "";
    popEventId = ev._id;
    pop.style.setProperty("--ev-bg", getComputedStyle(anchor).getPropertyValue("--ev-bg") || "");

    var head = el("div", "pop-head");
    var title = el("h3", "pop-title", ev.title);
    title.id = "ev-pop-title";
    head.appendChild(title);
    var close = el("button", "pop-close");
    close.type = "button";
    close.setAttribute("aria-label", "Close details");
    close.textContent = "×";
    close.addEventListener("click", function () { closePop(true); });
    head.appendChild(close);
    pop.appendChild(head);

    var chips = el("div", "pop-chips");
    chips.appendChild(el("span", "pop-chip is-type", TYPE_LABELS[ev.type] || "Event"));
    (ev.tags || []).forEach(function (tag) { chips.appendChild(el("span", "pop-chip", String(tag))); });
    pop.appendChild(chips);

    pop.appendChild(iconRow(ICON_CLOCK, el("span", null,
      longDate(parseYmd(ev.date)) + " · " + (t ? fmtHM(t.s) + " – " + fmtHM(t.e) : "All day"))));

    if (ev.reminder) {
      pop.appendChild(iconRow(ICON_BELL, el("span", null, "Reminder " + ev.reminder)));
    }

    if (ev.attendees && ev.attendees.length) {
      var people = el("div");
      people.appendChild(el("span", null, ev.attendees.length + (ev.attendees.length === 1 ? " attendee" : " attendees")));
      var list = el("div", "pop-people");
      ev.attendees.forEach(function (p) {
        var row = el("div", "pop-person");
        row.appendChild(el("span", "mini-av", initials(p.name)));
        row.appendChild(el("span", null, p.name));
        list.appendChild(row);
      });
      people.appendChild(list);
      pop.appendChild(iconRow(ICON_PEOPLE, people));
    }

    if (ev.type === "meeting") {
      var join = el("button", "pop-join", "Join meeting");
      join.type = "button";
      join.addEventListener("click", function () { meetingAction("join", ev._id); closePop(false); });
      pop.appendChild(join);
    }

    if (ev.sample === true) { pop.appendChild(el("p", "pop-sample", "Sample event for demonstration.")); }

    pop.hidden = false;
    positionPop(anchor);
    pop.focus();
  }

  document.addEventListener("click", function (e) {
    if (!pop.hidden && !clickedInside(e, pop)) { closePop(false); }
  });

  document.addEventListener("keydown", function (e) {
    if (e.key === "Escape" && !pop.hidden) { e.stopPropagation(); closePop(true); }
  }, true);

  $("tg-scroll").addEventListener("scroll", function () { closePop(false); });
  window.addEventListener("resize", function () { closePop(false); });

  /* ----- drawing ----- */

  function renderFoot() {
    var foot = $("cal-foot");
    foot.textContent = "";
    foot.appendChild(el("strong", null, longDate(selected)));

    var list = eventsByDate[ymd(selected)] || [];
    if (list.length) { foot.appendChild(document.createTextNode(": " + eventSummary(list))); }

    if (events.some(function (ev) { return ev.sample === true; })) {
      foot.appendChild(el("span", "cal-sample", "Events shown are sample data for demonstration."));
    }
  }

  function renderCalendar() {
    closePop(false);
    renderControls();

    $("view-month").hidden = mode !== "month";
    $("view-time").hidden = mode === "month";

    if (mode === "month") { renderMonth(); } else { renderTime(); }
    renderFoot();
    notifyRange();
  }

  /* ---------- 6. Public hooks for the backend ----------
     Spring Boot (or any script) can call these once data is loaded:
       BOX_OF_ART_LANDING.setUser({ name, role, photoUrl })
       BOX_OF_ART_LANDING.setNotifications([{ id, text, time, read }])
       BOX_OF_ART_LANDING.setEvents([{ date: "YYYY-MM-DD", title, type,
                                  start: "HH:MM", end: "HH:MM",
                                  tags, reminder, attendees: [{ name }] }])
     and may assign callbacks:
       onRangeChange(from, to, view)  the visible dates changed: load
                                      events for from..to (YYYY-MM-DD)
       onMeetingAction(action, code)  action: instant | schedule | join
       onProfileAction(action)        action: profile | settings | signout
       onNotificationClick(item)                                        */

  var api = {
    setUser: setUser,
    setNotifications: function (list) {
      if (!Array.isArray(list)) { return; }
      notifications = list.map(function (n) {
        return { id: String(n.id), text: String(n.text || ""), time: String(n.time || ""), read: n.read === true };
      });
      notificationsAreSample = false;
      renderNotifications();
    },
    setEvents: function (list) {
      if (!Array.isArray(list)) { return; }
      events = list.filter(function (ev) {
        return ev && /^\d{4}-\d{2}-\d{2}$/.test(String(ev.date)) && typeof ev.title === "string";
      });
      indexEvents();
      renderCalendar();
    },
    onRangeChange: null,
    onMeetingAction: null,
    onProfileAction: null,
    onNotificationClick: null,
    openLogin: openDeptLoginModal,
    closeLogin: closeDeptLoginModal
  };
  window.BOX_OF_ART_LANDING = api;

  /* ---------- 7. Department Login Modal (Opens when department is pressed) ---------- */

  var deptModal = $("dept-modal");
  var modalDeptInput = $("modal-departmentName");
  var modalPasswordInput = $("modal-password");
  var btnCloseDeptModal = $("btn-close-dept-modal");
  var topbarLoginBtn = $("topbar-login-btn");
  var deptLoginForm = $("dept-login-modal-form");
  var modalCsrfInput = $("modal-csrf");
  var csrfTokenRequest = null;
  var activeDepartmentSession = null;

  function isAuthenticatedForDepartment(deptName) {
    return !!(activeDepartmentSession &&
      activeDepartmentSession.authenticated &&
      activeDepartmentSession.departmentName &&
      deptName &&
      activeDepartmentSession.departmentName.trim().toLowerCase() === deptName.trim().toLowerCase());
  }

  function loadDepartmentSession() {
    fetch("/auth/session", {
      credentials: "same-origin",
      headers: { "Accept": "application/json" }
    })
      .then(function (res) {
        if (!res.ok) { return null; }
        return res.json();
      })
      .then(function (data) {
        if (!data || !data.authenticated || !data.departmentName || !data.dashboardUrl) { return; }
        activeDepartmentSession = data;
        if (topbarLoginBtn) {
          topbarLoginBtn.setAttribute("href", data.dashboardUrl);
          topbarLoginBtn.setAttribute("title", "Open " + data.departmentName + " Dashboard");
          var label = topbarLoginBtn.querySelector("span");
          if (label) { label.textContent = "My Dashboard"; }
        }
      })
      .catch(function () {
        /* Static preview mode (serve.js) has no backend session endpoint. */
      });
  }

  /* Spring Security requires a CSRF token on the modal's POST to /auth/login. */
  function loadCsrfToken() {
    if (modalCsrfInput && modalCsrfInput.value) {
      return Promise.resolve(modalCsrfInput.value);
    }
    if (!csrfTokenRequest) {
      csrfTokenRequest = fetch("/auth/csrf", {
        credentials: "same-origin",
        headers: { "Accept": "application/json" }
      })
        .then(function (res) {
          if (!res.ok) { throw new Error("CSRF token request failed: " + res.status); }
          return res.json();
        })
        .then(function (data) {
          if (modalCsrfInput && data && data.token) {
            modalCsrfInput.value = data.token;
          }
          return modalCsrfInput ? modalCsrfInput.value : "";
        })
        .catch(function () {
          csrfTokenRequest = null;
          return "";
        });
    }
    return csrfTokenRequest;
  }

  if (deptLoginForm) {
    loadCsrfToken();
    deptLoginForm.addEventListener("submit", function (e) {
      if (modalCsrfInput && modalCsrfInput.value) { return; }
      e.preventDefault();
      loadCsrfToken().then(function (token) {
        if (token) {
          deptLoginForm.submit();
          return;
        }
        // No backend available (static preview / server not running).
        toast("ERP backend is not running. Start Spring Boot, then open http://localhost:8080/ to sign in.");
      });
    });
  }

  function openDeptLoginModal(deptName) {
    if (!deptModal) { return; }
    loadCsrfToken();
    if (modalDeptInput) {
      modalDeptInput.value = deptName || "";
    }
    if (modalPasswordInput) {
      modalPasswordInput.value = "";
    }
    deptModal.hidden = false;
    document.body.style.overflow = "hidden";
    if (deptName && modalPasswordInput) {
      modalPasswordInput.focus();
    } else if (modalDeptInput) {
      modalDeptInput.focus();
    }
  }

  function closeDeptLoginModal() {
    if (!deptModal) { return; }
    deptModal.hidden = true;
    document.body.style.overflow = "";
  }

  if (deptModal) {
    deptModal.addEventListener("click", function (e) {
      if (e.target === deptModal) {
        closeDeptLoginModal();
      }
    });
  }

  if (btnCloseDeptModal) {
    btnCloseDeptModal.addEventListener("click", closeDeptLoginModal);
  }

  document.addEventListener("keydown", function (e) {
    if (e.key === "Escape" && deptModal && !deptModal.hidden) {
      closeDeptLoginModal();
    }
  });

  if (topbarLoginBtn) {
    topbarLoginBtn.addEventListener("click", function (e) {
      if (activeDepartmentSession && activeDepartmentSession.authenticated && activeDepartmentSession.dashboardUrl) {
        return;
      }
      e.preventDefault();
      openDeptLoginModal("");
    });
  }

  var modalToggleEye = $("btn-modal-toggle-password");
  if (modalToggleEye && modalPasswordInput) {
    modalToggleEye.addEventListener("click", function () {
      var isPw = modalPasswordInput.type === "password";
      modalPasswordInput.type = isPw ? "text" : "password";
      var openIcon = $("modal-eye-open");
      var closedIcon = $("modal-eye-closed");
      if (openIcon && closedIcon) {
        openIcon.style.display = isPw ? "none" : "block";
        closedIcon.style.display = isPw ? "block" : "none";
      }
    });
  }

  /* Department cards: open the login modal (or go straight to dashboard if already signed in). */
  Array.prototype.forEach.call(document.querySelectorAll("[data-department]"), function (card) {
    card.addEventListener("click", function (e) {
      var nameEl = card.querySelector(".dept-name");
      var deptName = nameEl ? nameEl.textContent.trim() : "";
      if (!deptName) { return; }
      if (isAuthenticatedForDepartment(deptName)) {
        return; // already signed in for this department; follow dashboard link
      }
      e.preventDefault();
      openDeptLoginModal(deptName);
    });
  });

  /* ---------- start ---------- */

  if (window.BOX_OF_ART_CURRENT_USER && typeof window.BOX_OF_ART_CURRENT_USER === "object") {
    setUser(window.BOX_OF_ART_CURRENT_USER);
  } else {
    renderUser();
  }
  loadDepartmentSession();
  if (window.location.search && /(?:^\?|&)logout(?:=|&|$)/.test(window.location.search)) {
    toast("You have been safely signed out.");
    if (window.history && window.history.replaceState) {
      window.history.replaceState({}, document.title, window.location.pathname);
    }
  }
  renderNotifications();

  events = sampleEvents();
  indexEvents();
  buildSelects();
  renderCalendar();
})();
