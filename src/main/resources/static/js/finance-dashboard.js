/* =============================================================================
   BOX OF ART ERP: Finance Dashboard Interactive Modules & Search
   Wires Imprest, PSV, Invoices, Payroll, and Budget modules to Spring Boot
   endpoints while keeping the existing Finance Dashboard layout intact.
   ============================================================================= */

(function () {
  "use strict";

  var MODULES = {
    imprest: {
      key: "imprest",
      title: "Imprest Management",
      subtitle: "Apply, track, approve, and retire staff imprest advances.",
      primaryLabel: "Requested Amount (KES)",
      secondaryLabel: null,
      titleLabel: "Purpose / Assignment",
      partyLabel: "Staff Member",
      categoryLabel: "Department / Unit",
      titlePlaceholder: "e.g. Regional audit travel allowance",
      partyPlaceholder: "e.g. Dr. Peter Kamau",
      categoryPlaceholder: "e.g. Field Audit",
      nextActions: {
        Pending: { label: "Approve", nextStatus: "Approved" },
        Approved: { label: "Mark Retired", nextStatus: "Retired" }
      }
    },
    psv: {
      key: "psv",
      title: "Payment Service Vouchers (PSV)",
      subtitle: "Raise, verify, approve, and settle payment service vouchers.",
      primaryLabel: "Voucher Amount (KES)",
      secondaryLabel: null,
      titleLabel: "Voucher Description",
      partyLabel: "Payee / Supplier",
      categoryLabel: "Expense Head",
      titlePlaceholder: "e.g. Annual ERP cloud renewal",
      partyPlaceholder: "e.g. Kenya Cloud Systems Ltd",
      categoryPlaceholder: "e.g. Infrastructure",
      nextActions: {
        Pending: { label: "Approve", nextStatus: "Approved" },
        Approved: { label: "Mark Paid", nextStatus: "Paid" }
      }
    },
    invoices: {
      key: "invoices",
      title: "Invoices & Payables",
      subtitle: "Record supplier invoices, track due dates, and process settlements.",
      primaryLabel: "Invoice Amount (KES)",
      secondaryLabel: null,
      titleLabel: "Invoice Description",
      partyLabel: "Vendor / Supplier",
      categoryLabel: "Expense Category",
      titlePlaceholder: "e.g. Enterprise fiber link Q2",
      partyPlaceholder: "e.g. Safaricom Business",
      categoryPlaceholder: "e.g. Utilities",
      nextActions: {
        Pending: { label: "Approve", nextStatus: "Approved" },
        Approved: { label: "Mark Paid", nextStatus: "Paid" }
      }
    },
    payroll: {
      key: "payroll",
      title: "Payroll Processing",
      subtitle: "Prepare monthly payroll batches, review statutory deductions, and authorize disbursement.",
      primaryLabel: "Gross Pay (KES)",
      secondaryLabel: "Deductions (KES)",
      titleLabel: "Payroll Batch / Period",
      partyLabel: "Staff / Unit",
      categoryLabel: "Pay Cycle",
      titlePlaceholder: "e.g. May 2026 Finance Payroll",
      partyPlaceholder: "e.g. Finance & Admin Unit (14 staff)",
      categoryPlaceholder: "e.g. Monthly Run",
      nextActions: {
        Pending: { label: "Approve", nextStatus: "Approved" },
        Approved: { label: "Disburse", nextStatus: "Processed" }
      }
    },
    budget: {
      key: "budget",
      title: "Departmental Budget Control",
      subtitle: "Allocate departmental vote heads, monitor spend, and track utilization.",
      primaryLabel: "Allocated (KES)",
      secondaryLabel: "Spent (KES)",
      titleLabel: "Vote Head / Line Item",
      partyLabel: "Responsible Unit",
      categoryLabel: "Fiscal Period",
      titlePlaceholder: "e.g. Staff Training & Capacity",
      partyPlaceholder: "e.g. Finance Department",
      categoryPlaceholder: "e.g. Q2 2026",
      nextActions: {
        "On Track": { label: "Mark Approved", nextStatus: "Approved" }
      }
    }
  };

  var activeModuleKey = null;
  var currentItems = [];

  function $(id) {
    return document.getElementById(id);
  }

  function formatKes(value) {
    var num = Number(value) || 0;
    return "KES " + num.toLocaleString("en-KE");
  }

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
    if (s === "paid" || s === "retired" || s === "processed" || s === "on track") {
      return "status status-completed";
    }
    if (s === "approved") {
      return "status status-approved";
    }
    if (s === "over budget" || s === "rejected") {
      return "status status-rejected";
    }
    return "status status-pending";
  }

  function updateActiveNav(moduleKey) {
    Array.prototype.forEach.call(document.querySelectorAll(".sidebar .nav-link"), function (link) {
      var targetModule = link.getAttribute("data-module-trigger");
      var navRole = link.getAttribute("data-nav");
      var isActive = moduleKey ? targetModule === moduleKey : navRole === "overview";
      link.classList.toggle("is-active", isActive);
      if (isActive) {
        link.setAttribute("aria-current", "page");
      } else {
        link.removeAttribute("aria-current");
      }
    });

    Array.prototype.forEach.call(document.querySelectorAll(".module-card[data-module-trigger]"), function (card) {
      card.classList.toggle("is-selected", card.getAttribute("data-module-trigger") === moduleKey);
    });
  }

  function showModuleFeedback(message, isError) {
    var box = $("module-feedback");
    if (!box) { return; }
    if (!message) {
      box.hidden = true;
      box.textContent = "";
      return;
    }
    box.textContent = message;
    box.className = isError ? "module-feedback module-feedback-error" : "module-feedback";
    box.hidden = false;
  }

  function renderSummary(meta, data) {
    var summary = $("module-summary");
    if (!summary) { return; }
    summary.textContent = "";

    var metrics = [
      { label: "Total Records", value: String(data.count || 0) },
      { label: meta.primaryLabel, value: formatKes(data.totalPrimaryKes) }
    ];

    if (meta.key === "payroll") {
      var netPay = (Number(data.totalPrimaryKes) || 0) - (Number(data.totalSecondaryKes) || 0);
      metrics.push({ label: "Total Deductions", value: formatKes(data.totalSecondaryKes) });
      metrics.push({ label: "Net Payroll", value: formatKes(netPay) });
    } else if (meta.key === "budget") {
      var allocated = Number(data.totalPrimaryKes) || 0;
      var spent = Number(data.totalSecondaryKes) || 0;
      var pct = allocated > 0 ? Math.round((spent / allocated) * 100) : 0;
      metrics.push({ label: "Spent to Date", value: formatKes(spent) });
      metrics.push({ label: "Utilization", value: pct + "%" });
    } else {
      metrics.push({ label: "Pending", value: String(data.pendingCount || 0) });
      metrics.push({ label: "Completed / Approved", value: String(data.completedCount || 0) });
    }

    metrics.forEach(function (m) {
      var card = document.createElement("div");
      card.className = "module-stat";
      var label = document.createElement("span");
      label.className = "module-stat-label";
      label.textContent = m.label;
      var val = document.createElement("strong");
      val.className = "module-stat-value";
      val.textContent = m.value;
      card.appendChild(label);
      card.appendChild(val);
      summary.appendChild(card);
    });
  }

  function renderTable(meta) {
    var headRow = $("module-table-head");
    var body = $("module-table-body");
    var filterEl = $("module-status-filter");
    if (!headRow || !body) { return; }

    headRow.textContent = "";
    body.textContent = "";

    var columns = ["Reference & Item", meta.partyLabel, meta.categoryLabel, "Date", meta.primaryLabel];
    if (meta.secondaryLabel) {
      columns.push(meta.secondaryLabel);
      columns.push(meta.key === "payroll" ? "Net Pay (KES)" : "Remaining (KES)");
    }
    columns.push("Status");
    columns.push("Action");

    columns.forEach(function (col) {
      var th = document.createElement("th");
      th.scope = "col";
      th.textContent = col;
      headRow.appendChild(th);
    });

    var filterVal = filterEl ? filterEl.value : "ALL";
    var filtered = currentItems.filter(function (item) {
      return filterVal === "ALL" || String(item.status).toLowerCase() === filterVal.toLowerCase();
    });

    if (!filtered.length) {
      var emptyTr = document.createElement("tr");
      var emptyTd = document.createElement("td");
      emptyTd.colSpan = columns.length;
      emptyTd.textContent = "No records match the selected status filter.";
      emptyTr.appendChild(emptyTd);
      body.appendChild(emptyTr);
      return;
    }

    filtered.forEach(function (item) {
      var tr = document.createElement("tr");

      var titleTh = document.createElement("th");
      titleTh.scope = "row";
      var nameSpan = document.createElement("span");
      nameSpan.className = "tx-name";
      nameSpan.textContent = item.title;
      var refSpan = document.createElement("span");
      refSpan.className = "tx-ref";
      refSpan.textContent = item.id;
      titleTh.appendChild(nameSpan);
      titleTh.appendChild(refSpan);
      tr.appendChild(titleTh);

      [item.party, item.category, item.date].forEach(function (text) {
        var td = document.createElement("td");
        td.textContent = text;
        tr.appendChild(td);
      });

      var primaryTd = document.createElement("td");
      primaryTd.className = "num";
      primaryTd.textContent = formatKes(item.amountKes);
      tr.appendChild(primaryTd);

      if (meta.secondaryLabel) {
        var secTd = document.createElement("td");
        secTd.className = "num";
        secTd.textContent = formatKes(item.secondaryAmountKes);
        tr.appendChild(secTd);

        var diffTd = document.createElement("td");
        diffTd.className = "num";
        diffTd.textContent = formatKes((Number(item.amountKes) || 0) - (Number(item.secondaryAmountKes) || 0));
        tr.appendChild(diffTd);
      }

      var statusTd = document.createElement("td");
      var badge = document.createElement("span");
      badge.className = statusClass(item.status);
      badge.textContent = item.status;
      statusTd.appendChild(badge);
      tr.appendChild(statusTd);

      var actionTd = document.createElement("td");
      var nextAction = meta.nextActions[item.status];
      if (nextAction) {
        var btn = document.createElement("button");
        btn.type = "button";
        btn.className = "module-action-btn";
        btn.textContent = nextAction.label;
        btn.addEventListener("click", function () {
          updateRecordStatus(meta.key, item.id, nextAction.nextStatus);
        });
        actionTd.appendChild(btn);
      } else {
        var doneSpan = document.createElement("span");
        doneSpan.className = "tx-ref";
        doneSpan.textContent = "Complete";
        actionTd.appendChild(doneSpan);
      }
      tr.appendChild(actionTd);

      body.appendChild(tr);
    });
  }

  function populateStatusFilter(items) {
    var filterEl = $("module-status-filter");
    if (!filterEl) { return; }
    var previous = filterEl.value || "ALL";
    var seen = { ALL: true };
    filterEl.textContent = "";

    var allOpt = document.createElement("option");
    allOpt.value = "ALL";
    allOpt.textContent = "All statuses";
    filterEl.appendChild(allOpt);

    items.forEach(function (item) {
      if (item.status && !seen[item.status]) {
        seen[item.status] = true;
        var opt = document.createElement("option");
        opt.value = item.status;
        opt.textContent = item.status;
        filterEl.appendChild(opt);
      }
    });

    filterEl.value = seen[previous] ? previous : "ALL";
  }

  function configureForm(meta) {
    $("module-title-label").textContent = meta.titleLabel;
    $("module-party-label").textContent = meta.partyLabel;
    $("module-category-label").textContent = meta.categoryLabel;
    $("module-amount-label").textContent = meta.primaryLabel;

    $("module-input-title").placeholder = meta.titlePlaceholder;
    $("module-input-party").placeholder = meta.partyPlaceholder;
    $("module-input-category").placeholder = meta.categoryPlaceholder;

    var secondaryWrap = $("module-secondary-wrap");
    var secondaryInput = $("module-input-secondary");
    if (meta.secondaryLabel) {
      $("module-secondary-label").textContent = meta.secondaryLabel;
      secondaryWrap.hidden = false;
      secondaryInput.value = "0";
    } else {
      secondaryWrap.hidden = true;
      secondaryInput.value = "0";
    }
  }

  function loadModule(moduleKey, shouldScroll) {
    var meta = MODULES[moduleKey];
    if (!meta) { return; }

    activeModuleKey = moduleKey;
    updateActiveNav(moduleKey);
    showModuleFeedback("", false);

    var panel = $("finance-module-panel");
    if (panel) {
      panel.hidden = false;
    }

    $("module-panel-title").textContent = meta.title;
    $("module-panel-subtitle").textContent = meta.subtitle;
    configureForm(meta);

    Array.prototype.forEach.call(document.querySelectorAll(".module-tab[data-module-trigger]"), function (tab) {
      var active = tab.getAttribute("data-module-trigger") === moduleKey;
      tab.classList.toggle("is-active", active);
      tab.setAttribute("aria-selected", String(active));
    });

    fetch("/departments/finance/modules/" + encodeURIComponent(moduleKey), {
      credentials: "same-origin",
      headers: { "Accept": "application/json" }
    })
      .then(function (res) {
        if (!res.ok) {
          throw new Error("Unable to load " + meta.title + " (" + res.status + ").");
        }
        return res.json();
      })
      .then(function (data) {
        currentItems = Array.isArray(data.items) ? data.items : [];
        renderSummary(meta, data);
        populateStatusFilter(currentItems);
        renderTable(meta);
        if (shouldScroll && panel) {
          panel.scrollIntoView({ behavior: "smooth", block: "start" });
        }
      })
      .catch(function (err) {
        showModuleFeedback(err.message || "Unable to load module records.", true);
      });
  }

  function updateRecordStatus(moduleKey, id, nextStatus) {
    var meta = MODULES[moduleKey];
    if (!meta) { return; }

    fetch("/departments/finance/modules/" + encodeURIComponent(moduleKey) + "/" + encodeURIComponent(id) + "/status", {
      method: "PATCH",
      credentials: "same-origin",
      headers: getCsrfHeaders(),
      body: JSON.stringify({ status: nextStatus })
    })
      .then(function (res) {
        return res.json().then(function (data) {
          if (!res.ok) {
            throw new Error(data && data.error ? data.error : "Status update failed.");
          }
          return data;
        });
      })
      .then(function (data) {
        currentItems = Array.isArray(data.items) ? data.items : [];
        renderSummary(meta, data);
        populateStatusFilter(currentItems);
        renderTable(meta);
        showModuleFeedback("Updated " + id + " to " + nextStatus + ".", false);
      })
      .catch(function (err) {
        showModuleFeedback(err.message || "Unable to update status.", true);
      });
  }

  function closeModulePanel() {
    var panel = $("finance-module-panel");
    if (panel) { panel.hidden = true; }
    activeModuleKey = null;
    updateActiveNav(null);
    if (window.history && window.history.replaceState) {
      window.history.replaceState({}, document.title, window.location.pathname);
    }
  }

  function bindModuleTriggers() {
    Array.prototype.forEach.call(document.querySelectorAll("[data-module-trigger]"), function (el) {
      el.addEventListener("click", function (e) {
        e.preventDefault();
        var key = el.getAttribute("data-module-trigger");
        if (key && MODULES[key]) {
          if (window.history && window.history.replaceState) {
            window.history.replaceState({}, document.title, "#module-" + key);
          }
          loadModule(key, true);
        }
      });
    });

    var overviewLink = document.querySelector('[data-nav="overview"]');
    if (overviewLink) {
      overviewLink.addEventListener("click", function (e) {
        e.preventDefault();
        closeModulePanel();
        window.scrollTo({ top: 0, behavior: "smooth" });
      });
    }

    var closeBtn = $("module-close-btn");
    if (closeBtn) {
      closeBtn.addEventListener("click", closeModulePanel);
    }

    var filterEl = $("module-status-filter");
    if (filterEl) {
      filterEl.addEventListener("change", function () {
        if (activeModuleKey && MODULES[activeModuleKey]) {
          renderTable(MODULES[activeModuleKey]);
        }
      });
    }

    var form = $("module-create-form");
    if (form) {
      form.addEventListener("submit", function (e) {
        e.preventDefault();
        if (!activeModuleKey || !MODULES[activeModuleKey]) { return; }
        var meta = MODULES[activeModuleKey];

        var payload = {
          title: $("module-input-title").value.trim(),
          party: $("module-input-party").value.trim(),
          category: $("module-input-category").value.trim(),
          date: $("module-input-date").value,
          amountKes: Number($("module-input-amount").value) || 0,
          secondaryAmountKes: Number($("module-input-secondary").value) || 0
        };

        fetch("/departments/finance/modules/" + encodeURIComponent(activeModuleKey), {
          method: "POST",
          credentials: "same-origin",
          headers: getCsrfHeaders(),
          body: JSON.stringify(payload)
        })
          .then(function (res) {
            return res.json().then(function (data) {
              if (!res.ok) {
                throw new Error(data && data.error ? data.error : "Unable to save record.");
              }
              return data;
            });
          })
          .then(function (data) {
            form.reset();
            $("module-input-secondary").value = "0";
            currentItems = Array.isArray(data.items) ? data.items : [];
            renderSummary(meta, data);
            populateStatusFilter(currentItems);
            renderTable(meta);
            showModuleFeedback("Added new " + meta.key + " record" + (data.created ? " (" + data.created.id + ")" : "") + ".", false);
          })
          .catch(function (err) {
            showModuleFeedback(err.message || "Unable to save record.", true);
          });
      });
    }
  }

  function bindDashboardSearch() {
    var searchForm = document.querySelector(".topbar .search");
    var searchInput = $("search");
    if (!searchInput) { return; }

    function applyFilter() {
      var q = searchInput.value.trim().toLowerCase();
      var rows = document.querySelectorAll('#tx-title').length
        ? document.querySelectorAll('section[aria-labelledby="tx-title"] tbody tr')
        : [];
      Array.prototype.forEach.call(rows, function (tr) {
        var text = tr.textContent.toLowerCase();
        tr.hidden = !!(q && text.indexOf(q) === -1);
      });
    }

    searchInput.addEventListener("input", applyFilter);
    if (searchForm) {
      searchForm.addEventListener("submit", function (e) {
        e.preventDefault();
        var q = searchInput.value.trim().toLowerCase();
        if (MODULES[q]) {
          loadModule(q, true);
          return;
        }
        applyFilter();
        var txSection = $("tx-title");
        if (txSection) {
          txSection.scrollIntoView({ behavior: "smooth", block: "start" });
        }
      });
    }
  }

  function openHashModuleIfPresent() {
    var hash = window.location.hash || "";
    var match = /^#module-(imprest|psv|invoices|payroll|budget)$/i.exec(hash);
    if (match) {
      loadModule(match[1].toLowerCase(), false);
    }
  }

  document.addEventListener("DOMContentLoaded", function () {
    bindModuleTriggers();
    bindDashboardSearch();
    openHashModuleIfPresent();
  });
})();
