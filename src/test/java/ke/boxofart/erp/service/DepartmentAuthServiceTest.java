package ke.boxofart.erp.service;

import jakarta.servlet.http.HttpServletRequest;
import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.entity.DepartmentCredential;
import ke.boxofart.erp.repository.DepartmentCredentialRepository;
import ke.boxofart.erp.repository.DepartmentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.lang.NonNull;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.*;

class DepartmentAuthServiceTest {

        @Test
        void changesPasswordOnlyAfterCurrentPasswordIsVerified() {
                Department department = new Department("ICT Department", "ICT", "HOD", "hod@example.com");
                DepartmentCredential credential = new DepartmentCredential(department, "old-hash");
                credential.setFailedLoginAttempts(3);

                DepartmentRepository departments = mock(DepartmentRepository.class);
                when(departments.findById(1L)).thenReturn(Optional.of(department));
                DepartmentCredentialRepository credentials = mock(DepartmentCredentialRepository.class);
                when(credentials.findByDepartment(department)).thenReturn(Optional.of(credential));
                PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
                when(passwordEncoder.matches("current-password", "old-hash")).thenReturn(true);
                when(passwordEncoder.encode("new-password")).thenReturn("new-hash");
                AuditLogService auditLogService = mock(AuditLogService.class);
                EmailNotificationService emailService = mock(EmailNotificationService.class);
                when(emailService.sendDepartmentPasswordChangeNotification(
                                "hod@example.com", "HOD", "ICT Department")).thenReturn(true);
                HttpServletRequest request = mock(HttpServletRequest.class);

                DepartmentAuthService service = new DepartmentAuthService(
                                departments, credentials, passwordEncoder, auditLogService, emailService);

                DepartmentAuthService.PasswordChangeResult result = service.changeDepartmentPassword(
                                1L, "current-password", "new-password", request);

                assertEquals(DepartmentAuthService.PasswordChangeResult.SUCCESS, result);
                assertEquals("new-hash", credential.getPasswordHash());
                assertEquals(0, credential.getFailedLoginAttempts());
                assertFalse(credential.isLocked());
                verify(credentials).save(credential);
                verify(emailService).sendDepartmentPasswordChangeNotification(
                                "hod@example.com", "HOD", "ICT Department");
                verify(auditLogService).recordEvent(
                                eq("ICT Department"),
                                eq("ICT Department"),
                                eq("DEPT_PASSWORD_CHANGE"),
                                eq("SUCCESS"),
                                same(request),
                                anyString());
        }

        @Test
        void rejectsPasswordChangeWhenCurrentPasswordDoesNotMatch() {
                Department department = new Department("ICT Department", "ICT", "HOD", "hod@example.com");
                DepartmentCredential credential = new DepartmentCredential(department, "old-hash");

                DepartmentRepository departments = mock(DepartmentRepository.class);
                when(departments.findById(1L)).thenReturn(Optional.of(department));
                DepartmentCredentialRepository credentials = mock(DepartmentCredentialRepository.class);
                when(credentials.findByDepartment(department)).thenReturn(Optional.of(credential));
                PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
                when(passwordEncoder.matches("wrong-password", "old-hash")).thenReturn(false);
                AuditLogService auditLogService = mock(AuditLogService.class);
                EmailNotificationService emailService = mock(EmailNotificationService.class);
                HttpServletRequest request = mock(HttpServletRequest.class);

                DepartmentAuthService service = new DepartmentAuthService(
                                departments, credentials, passwordEncoder, auditLogService, emailService);

                DepartmentAuthService.PasswordChangeResult result = service.changeDepartmentPassword(
                                1L, "wrong-password", "new-password", request);

                assertEquals(DepartmentAuthService.PasswordChangeResult.INVALID_CURRENT_PASSWORD, result);
                assertEquals("old-hash", credential.getPasswordHash());
                assertEquals(1, credential.getFailedLoginAttempts());
                verify(credentials).save(credential);
                verify(passwordEncoder, never()).encode(anyString());
                verifyNoInteractions(emailService);
        }

        @Test
        void locksAccountAfterRepeatedIncorrectCurrentPasswords() {
                Department department = new Department("ICT Department", "ICT", "HOD", "hod@example.com");
                DepartmentCredential credential = new DepartmentCredential(department, "old-hash");
                credential.setFailedLoginAttempts(4);
                DepartmentRepository departments = mock(DepartmentRepository.class);
                when(departments.findById(1L)).thenReturn(Optional.of(department));
                DepartmentCredentialRepository credentials = mock(DepartmentCredentialRepository.class);
                when(credentials.findByDepartment(department)).thenReturn(Optional.of(credential));
                PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
                when(passwordEncoder.matches("wrong-password", "old-hash")).thenReturn(false);
                AuditLogService auditLogService = mock(AuditLogService.class);
                EmailNotificationService emailService = mock(EmailNotificationService.class);

                DepartmentAuthService service = new DepartmentAuthService(
                                departments, credentials, passwordEncoder, auditLogService, emailService);

                DepartmentAuthService.PasswordChangeResult result = service.changeDepartmentPassword(
                                1L, "wrong-password", "new-password", mock(HttpServletRequest.class));

                assertEquals(DepartmentAuthService.PasswordChangeResult.ACCOUNT_LOCKED, result);
                assertTrue(credential.isLocked());
                verify(credentials).save(credential);
                verify(passwordEncoder, never()).encode(anyString());
                verifyNoInteractions(emailService);
        }

        @SuppressWarnings("null")
        @Test
        void doesNotAllowLockedAccountToChangeItsPassword() {
                Department department = new Department("ICT Department", "ICT", "HOD", "hod@example.com");
                DepartmentCredential credential = new DepartmentCredential(department, "old-hash");
                credential.setLocked(true);
                DepartmentRepository departments = mock(DepartmentRepository.class);
                when(departments.findById(1L)).thenReturn(Optional.of(department));
                DepartmentCredentialRepository credentials = mock(DepartmentCredentialRepository.class);
                when(credentials.findByDepartment(department)).thenReturn(Optional.of(credential));
                PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
                AuditLogService auditLogService = mock(AuditLogService.class);
                EmailNotificationService emailService = mock(EmailNotificationService.class);

                DepartmentAuthService service = new DepartmentAuthService(
                                departments, credentials, passwordEncoder, auditLogService, emailService);

                DepartmentAuthService.PasswordChangeResult result = service.changeDepartmentPassword(
                                1L, "current-password", "new-password", mock(HttpServletRequest.class));

                assertEquals(DepartmentAuthService.PasswordChangeResult.ACCOUNT_LOCKED, result);
                verify(passwordEncoder, never()).matches(anyString(), anyString());
                verify(credentials, never()).save(nonNullMatcher(any(DepartmentCredential.class)));
                verifyNoInteractions(emailService);
        }

        @NonNull
        @SuppressWarnings("null")
        private static <T> T nonNullMatcher(T matcherResult) {
                return matcherResult;
        }
}
