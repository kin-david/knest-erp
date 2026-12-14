/* =============================================================================
   BOX OF ART ERP: Department Login Client Logic
   Clean vanilla JS with zero third-party dependencies.
   ============================================================================= */

(function () {
  "use strict";

  document.addEventListener("DOMContentLoaded", function () {
    initShowHidePassword();
    initUrlDeptPrefill();
    initForgotPasswordToggle();
  });

  /* ---------- 1. Show / Hide Password Toggle ---------- */
  function initShowHidePassword() {
    var toggleBtn = document.getElementById("btn-toggle-password");
    var passwordInput = document.getElementById("password");
    var eyeOpen = document.getElementById("icon-eye-open");
    var eyeClosed = document.getElementById("icon-eye-closed");

    if (!toggleBtn || !passwordInput) {
      return;
    }

    toggleBtn.addEventListener("click", function () {
      var isPassword = passwordInput.getAttribute("type") === "password";
      passwordInput.setAttribute("type", isPassword ? "text" : "password");

      if (eyeOpen && eyeClosed) {
        eyeOpen.style.display = isPassword ? "none" : "block";
        eyeClosed.style.display = isPassword ? "block" : "none";
      }

      toggleBtn.setAttribute("aria-label", isPassword ? "Hide password" : "Show password");
    });
  }

  /* ---------- 2. URL Department Prefill & Auto Focus ---------- */
  function initUrlDeptPrefill() {
    var deptInput = document.getElementById("departmentName");
    var passwordInput = document.getElementById("password");

    if (!deptInput) {
      return;
    }

    // Check query param ?dept=...
    var params = new URLSearchParams(window.location.search);
    var deptParam = params.get("dept");

    if (deptParam && !deptInput.value) {
      deptInput.value = deptParam;
      if (passwordInput) {
        passwordInput.focus();
      }
    } else if (deptInput.value && passwordInput) {
      passwordInput.focus();
    } else {
      deptInput.focus();
    }
  }

  /* ---------- 3. Forgot Password Advisory Toggle ---------- */
  function initForgotPasswordToggle() {
    var btn = document.getElementById("btn-forgot-password");
    var panel = document.getElementById("forgot-password-panel");
    if (!btn || !panel) {
      return;
    }

    btn.addEventListener("click", function () {
      var willShow = panel.hidden;
      panel.hidden = !willShow;
      btn.setAttribute("aria-expanded", String(willShow));
    });
  }

})();
