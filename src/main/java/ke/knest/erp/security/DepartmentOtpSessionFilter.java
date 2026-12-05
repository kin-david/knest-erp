package ke.knest.erp.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import ke.knest.erp.service.DepartmentAuthService;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Security filter ensuring no user can access departmental dashboard URLs
 * without completing weekly OTP verification when required.
 */
@Component
public class DepartmentOtpSessionFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();

        // Check if path is within protected departmental area
        if (path.startsWith("/departments")) {
            HttpSession session = request.getSession(false);

            if (session == null) {
                response.sendRedirect(request.getContextPath() + "/auth/login?error=SessionExpired");
                return;
            }

            Boolean otpVerified = (Boolean) session.getAttribute(DepartmentAuthService.SESSION_OTP_VERIFIED);
            Long authDeptId = (Long) session.getAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_ID);

            // If OTP verification is pending or incomplete
            if (authDeptId == null || !Boolean.TRUE.equals(otpVerified)) {
                // If there's a pending department OTP session, redirect to OTP verification
                if (session.getAttribute(DepartmentAuthService.SESSION_PENDING_DEPT_ID) != null) {
                    response.sendRedirect(request.getContextPath() + "/auth/verify-otp?warn=OtpRequired");
                } else {
                    response.sendRedirect(request.getContextPath() + "/auth/login?error=AuthenticationRequired");
                }
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}

