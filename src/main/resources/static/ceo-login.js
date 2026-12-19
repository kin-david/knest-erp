(function () {
  "use strict";

  // If already signed in as a portal admin/CEO, go straight to the dashboard.
  (async function redirectIfSignedIn() {
    try {
      var res = await fetch("/api/admin/session", { credentials: "same-origin" });
      if (res.ok) {
        var data = await res.json().catch(function () { return null; });
        if (data && data.authenticated) {
          window.location.replace("ceo-dashboard.html");
          return;
        }
      }
    } catch (_) { /* stay on login page */ }
  })();

  var form = document.getElementById("ceo-login-form");
  var usernameInput = document.getElementById("ceo-username");
  var passwordInput = document.getElementById("ceo-password");
  var errorBox = document.getElementById("login-error");
  var successBox = document.getElementById("login-success");
  var submitBtn = document.getElementById("ceo-login-submit");

  function showMessage(el, message) {
    el.textContent = message;
    el.hidden = !message;
  }

  function clearMessages() {
    showMessage(errorBox, "");
    showMessage(successBox, "");
  }

  async function login(username, password) {
    if (window.BoaPortalApi && window.BoaPortalApi.admin && typeof window.BoaPortalApi.admin.login === "function") {
      return window.BoaPortalApi.admin.login(username, password);
    }
    var response = await fetch("/api/admin/login", {
      method: "POST",
      credentials: "same-origin",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username: username, password: password })
    });
    var data = await response.json().catch(function () { return {}; });
    if (!response.ok) {
      throw new Error(data.message || "Login failed.");
    }
    return data;
  }

  if (!form) {
    return;
  }

  form.addEventListener("submit", async function (event) {
    event.preventDefault();
    clearMessages();

    var username = usernameInput.value.trim();
    var password = passwordInput.value;

    if (!username || !password) {
      showMessage(errorBox, "Enter your username and password.");
      return;
    }

    submitBtn.disabled = true;
    submitBtn.textContent = "Signing in...";

    try {
      var user = await login(username, password);
      var name = (user && (user.fullName || user.username)) || "CEO";
      showMessage(successBox, "Welcome, " + name + ". Redirecting...");
      window.setTimeout(function () {
        window.location.href = "ceo-dashboard.html";
      }, 700);
    } catch (err) {
      showMessage(errorBox, err && err.message ? err.message : "Login failed. Check your credentials.");
      submitBtn.disabled = false;
      submitBtn.textContent = "Sign in";
    }
  });
})();
