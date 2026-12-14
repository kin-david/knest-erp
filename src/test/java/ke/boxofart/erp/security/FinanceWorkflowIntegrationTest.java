package ke.boxofart.erp.security;

import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.entity.DepartmentCredential;
import ke.boxofart.erp.repository.DepartmentCredentialRepository;
import ke.boxofart.erp.repository.DepartmentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.lang.NonNull;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Objects;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "BOX_OF_ART_DEVELOPER_INITIAL_PASSWORD=test-dev-secret-123"
})
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class FinanceWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private DepartmentCredentialRepository credentialRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void protectsFinanceDashboardAndCompletesFullLoginToLogoutWorkflow() throws Exception {
        // 1. Unauthenticated direct access to Finance Dashboard must redirect to Finance login
        mockMvc.perform(get("/departments/finance-department/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login?error=AuthenticationRequired&dept=Finance+Department"));

        // 2. Finance Login page displays BOX OF ART branding, Finance Department heading, and Forgot password option
        mockMvc.perform(get("/auth/login").param("dept", "Finance Department"))
                .andExpect(status().isOk())
                .andExpect(content().string(nonNullMatcher(containsString("BOX OF ART"))))
                .andExpect(content().string(nonNullMatcher(containsString("Finance Department"))))
                .andExpect(content().string(nonNullMatcher(containsString("Forgot password?"))));

        // 3. Provision a Finance Department password (as authorized developer would)
        Department finance = departmentRepository.findByNameIgnoreCase("Finance Department").orElseThrow();
        DepartmentCredential cred = credentialRepository.findByDepartment(finance)
                .orElseGet(() -> new DepartmentCredential(finance, ""));
        cred.setPasswordHash(passwordEncoder.encode("finance-secret-2026"));
        cred.setLocked(false);
        cred.setFailedLoginAttempts(0);
        credentialRepository.save(cred);

        // 4. Invalid credentials are rejected with error message
        mockMvc.perform(post("/auth/login")
                        .with(nonNullMatcher(csrf()))
                        .param("departmentName", "Finance Department")
                        .param("password", "wrong-password"))
                .andExpect(status().isOk())
                .andExpect(content().string(nonNullMatcher(containsString("Invalid department name or password."))));

        // 5. Valid Finance credentials redirect to Finance Dashboard
        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .with(nonNullMatcher(csrf()))
                        .param("departmentName", "Finance Department")
                        .param("password", "finance-secret-2026"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/departments/finance-department/dashboard"))
                .andReturn();

        MockHttpSession session = Objects.requireNonNull((MockHttpSession) loginResult.getRequest().getSession(false));

        // 6. Authenticated Finance session renders Finance Dashboard with all 5 modules
        mockMvc.perform(get("/departments/finance-department/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(nonNullMatcher(containsString("Imprest"))))
                .andExpect(content().string(nonNullMatcher(containsString("PSV"))))
                .andExpect(content().string(nonNullMatcher(containsString("Invoices"))))
                .andExpect(content().string(nonNullMatcher(containsString("Payroll"))))
                .andExpect(content().string(nonNullMatcher(containsString("Budget"))));

        // 7. Functional Finance module endpoints are accessible while authenticated
        mockMvc.perform(get("/departments/finance/modules/budget").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(nonNullMatcher(containsString("Staff Salaries"))));

        // 8. Logout redirects to the main ERP landing page and invalidates access
        mockMvc.perform(post("/auth/logout").with(nonNullMatcher(csrf())).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?logout"));

        mockMvc.perform(get("/departments/finance-department/dashboard").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login?error=AuthenticationRequired&dept=Finance+Department"));
    }

    @NonNull
    @SuppressWarnings("null")
    private static <T> T nonNullMatcher(T matcherResult) {
        return matcherResult;
    }
}
