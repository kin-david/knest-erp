package ke.boxofart.erp.config;

import ke.boxofart.erp.entity.AuthAuditLog;
import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.entity.DepartmentCredential;
import ke.boxofart.erp.entity.Developer;
import ke.boxofart.erp.repository.AuthAuditLogRepository;
import ke.boxofart.erp.repository.DepartmentCredentialRepository;
import ke.boxofart.erp.repository.DepartmentRepository;
import ke.boxofart.erp.repository.DeveloperRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatcher;
import org.springframework.lang.NonNull;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class DataInitializerTest {

    @Test
    void usesDefaultDeveloperPasswordWhenNotConfigured() {
        DeveloperRepository developers = mock(DeveloperRepository.class);
        when(developers.existsByUsernameIgnoreCase("boxofart.developer")).thenReturn(false);
        DepartmentRepository departments = mock(DepartmentRepository.class);
        DepartmentCredentialRepository credentials = mock(DepartmentCredentialRepository.class);
        when(departments.findByNameIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(credentials.findByDepartment(any(Department.class))).thenReturn(Optional.empty());
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");

        DataInitializer initializer = new DataInitializer(
                departments,
                credentials,
                developers,
                mock(AuthAuditLogRepository.class),
                passwordEncoder,
                "",
                "12345!");

        initializer.run();

        verify(passwordEncoder).encode("Developer@2026");
        verify(developers).save(nonNullMatcher(any(Developer.class)));
    }

    @Test
    void requiresMinimumPasswordLengthWhenCreatingDeveloperAccount() {
        DeveloperRepository developers = mock(DeveloperRepository.class);
        when(developers.existsByUsernameIgnoreCase("boxofart.developer")).thenReturn(false);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

        DataInitializer initializer = new DataInitializer(
                mock(DepartmentRepository.class),
                mock(DepartmentCredentialRepository.class),
                developers,
                mock(AuthAuditLogRepository.class),
                passwordEncoder,
                "short",
                "12345!");

        assertThrows(IllegalStateException.class, initializer::run);
        verify(developers, never()).save(nonNullMatcher(any(Developer.class)));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void usesConfiguredPasswordWhenCreatingDeveloperAccount() {
        DeveloperRepository developers = mock(DeveloperRepository.class);
        when(developers.existsByUsernameIgnoreCase("boxofart.developer")).thenReturn(false);
        Department department = new Department("Seeded department", "SEED", "HOD", "hod@example.com");
        DepartmentRepository departments = mock(DepartmentRepository.class);
        DepartmentCredentialRepository credentials = mock(DepartmentCredentialRepository.class);
        when(departments.findByNameIgnoreCase(anyString())).thenReturn(Optional.of(department));
        when(credentials.findByDepartment(any(Department.class))).thenReturn(Optional.of(new DepartmentCredential(department, "existing")));
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(passwordEncoder.encode("local-only-strong-secret")).thenReturn("encoded-secret");

        DataInitializer initializer = new DataInitializer(
                departments,
                credentials,
                developers,
                mock(AuthAuditLogRepository.class),
                passwordEncoder,
                "local-only-strong-secret",
                "12345!");

        initializer.run();

        verify(passwordEncoder).encode("local-only-strong-secret");
        verify(developers).save(nonNullMatcher(argThat(
                (ArgumentMatcher<Developer>) developer -> "encoded-secret".equals(developer.getPasswordHash()))));
    }

    @Test
    void resetsExistingDepartmentCredentialsOnStartup() {
        DeveloperRepository developers = mock(DeveloperRepository.class);
        when(developers.existsByUsernameIgnoreCase("boxofart.developer")).thenReturn(true);
        Department department = new Department("Seeded department", "SEED", "HOD", "hod@example.com");
        DepartmentRepository departments = mock(DepartmentRepository.class);
        DepartmentCredentialRepository credentials = mock(DepartmentCredentialRepository.class);
        when(departments.findByNameIgnoreCase(anyString())).thenReturn(Optional.of(department));
        when(credentials.findByDepartment(any(Department.class))).thenReturn(Optional.of(new DepartmentCredential(department, "existing")));
        AuthAuditLogRepository auditLogs = mock(AuthAuditLogRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(passwordEncoder.encode("12345!")).thenReturn("encoded-dept");

        DataInitializer initializer = new DataInitializer(
                departments,
                credentials,
                developers,
                auditLogs,
                passwordEncoder,
                "",
                "12345!");

        initializer.run();

        verify(departments, never()).save(nonNullMatcher(any(Department.class)));
        verify(credentials, times(8)).save(nonNullMatcher(any(DepartmentCredential.class)));
        verify(passwordEncoder, times(8)).encode("12345!");
        verifyNoInteractions(auditLogs);
    }

    @Test
    void provisionsDepartmentsAndConfiguredCredentialsWhenMissing() {
        DeveloperRepository developers = mock(DeveloperRepository.class);
        when(developers.existsByUsernameIgnoreCase("boxofart.developer")).thenReturn(true);
        DepartmentRepository departments = mock(DepartmentRepository.class);
        when(departments.findByNameIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(departments.save(any(Department.class))).thenAnswer(inv -> inv.getArgument(0));
        DepartmentCredentialRepository credentials = mock(DepartmentCredentialRepository.class);
        when(credentials.findByDepartment(any(Department.class))).thenReturn(Optional.empty());
        AuthAuditLogRepository auditLogs = mock(AuthAuditLogRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(passwordEncoder.encode("12345!")).thenReturn("encoded-dept");

        DataInitializer initializer = new DataInitializer(
                departments,
                credentials,
                developers,
                auditLogs,
                passwordEncoder,
                "",
                "12345!");

        initializer.run();

        verify(departments, times(8)).save(nonNullMatcher(any(Department.class)));
        verify(auditLogs, times(8)).save(nonNullMatcher(any(AuthAuditLog.class)));
        verify(credentials, times(8)).save(nonNullMatcher(any(DepartmentCredential.class)));
        verify(passwordEncoder, times(8)).encode("12345!");
    }

    @NonNull
    @SuppressWarnings("null")
    private static <T> T nonNullMatcher(T matcherResult) {
        return matcherResult;
    }
}