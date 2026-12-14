/* =============================================================================
   BOX OF ART ERP: Department Login & OTP Verification Client Logic
   Clean vanilla JS with zero third-party dependencies.
   ============================================================================= */

(function () {
  "use strict";

  document.addEventListener("DOMContentLoaded", function () {
    initShowHidePassword();
    initUrlDeptPrefill();
    initOtpInputs();
    initOtpTimer();
    initResendCooldown();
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

  /* ---------- 3. 6-Digit OTP Box Management ---------- */
  function initOtpInputs() {
    var boxes = document.querySelectorAll(".otp-digit");
    var hiddenInput = document.getElementById("otpCode");
    var form = document.getElementById("otp-form");

    if (!boxes.length || !hiddenInput) {
      return;
    }

    // Auto-focus first box
    boxes[0].focus();

    function syncHiddenCode() {
      var fullCode = "";
      boxes.forEach(function (box) {
        fullCode += box.value;
      });
      hiddenInput.value = fullCode;
    }

    boxes.forEach(function (box, idx) {
      // Keydown handling for Backspace & arrow keys
      box.addEventListener("keydown", function (e) {
        if (e.key === "Backspace") {
          if (!box.value && idx > 0) {
            boxes[idx - 1].focus();
            boxes[idx - 1].value = "";
          } else {
            box.value = "";
          }
          syncHiddenCode();
          e.preventDefault();
        } else if (e.key === "ArrowLeft" && idx > 0) {
          boxes[idx - 1].focus();
        } else if (e.key === "ArrowRight" && idx < boxes.length - 1) {
          boxes[idx + 1].focus();
        }
      });

      // Input event handling
      box.addEventListener("input", function (e) {
        var val = box.value.replace(/[^0-9]/g, "");
        box.value = val ? val.charAt(val.length - 1) : "";

        if (box.value && idx < boxes.length - 1) {
          boxes[idx + 1].focus();
        }
        syncHiddenCode();
      });

      // Paste handling across all 6 boxes
      box.addEventListener("paste", function (e) {
        e.preventDefault();
        var clipboardData = e.clipboardData || window.clipboardData;
        var pastedText = clipboardData.getData("text").replace(/[^0-9]/g, "");

        if (!pastedText) {
          return;
        }

        for (var i = 0; i < boxes.length; i++) {
          if (i < pastedText.length) {
            boxes[i].value = pastedText.charAt(i);
          }
        }

        syncHiddenCode();

        var nextFocusIdx = Math.min(pastedText.length, boxes.length - 1);
        boxes[nextFocusIdx].focus();
      });
    });

    if (form) {
      form.addEventListener("submit", function (e) {
        syncHiddenCode();
        if (hiddenInput.value.length !== 6) {
          e.preventDefault();
          alert("Please enter all 6 digits of the verification code.");
        }
      });
    }
  }

  /* ---------- 4. 5-Minute OTP Expiry Countdown ---------- */
  function initOtpTimer() {
    var timerDisplay = document.getElementById("otp-timer-display");
    var submitBtn = document.getElementById("btn-verify-submit");
    if (!timerDisplay) {
      return;
    }

    var totalSeconds = 5 * 60; // 5 minutes

    function update() {
      var minutes = Math.floor(totalSeconds / 60);
      var seconds = totalSeconds % 60;

      timerDisplay.textContent = (minutes < 10 ? "0" : "") + minutes + ":" + (seconds < 10 ? "0" : "") + seconds;

      if (totalSeconds <= 60) {
        timerDisplay.classList.add("warning");
      }

      if (totalSeconds <= 0) {
        timerDisplay.textContent = "Expired (00:00)";
        if (submitBtn) {
          submitBtn.disabled = true;
        }
        var note = document.getElementById("otp-expiry-note");
        if (note) {
          note.hidden = false;
        }
        return;
      }

      totalSeconds--;
      window.setTimeout(update, 1000);
    }

    update();
  }

  /* ---------- 5. Resend 60-Second Cooldown ---------- */
  function initResendCooldown() {
    var resendBtn = document.getElementById("btn-resend-otp");
    var cooldownLabel = document.getElementById("resend-cooldown-timer");
    if (!resendBtn) {
      return;
    }

    var cooldown = parseInt(resendBtn.getAttribute("data-cooldown") || "0", 10);
    if (cooldown <= 0) {
      return;
    }

    resendBtn.disabled = true;

    function tick() {
      if (cooldown <= 0) {
        resendBtn.disabled = false;
        if (cooldownLabel) {
          cooldownLabel.textContent = "";
        }
        return;
      }

      if (cooldownLabel) {
        cooldownLabel.textContent = "(" + cooldown + "s)";
      }
      cooldown--;
      window.setTimeout(tick, 1000);
    }

    tick();
  }

})();

