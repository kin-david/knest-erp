package ke.boxofart.erp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import ke.boxofart.erp.entity.AuthAuditLog;
import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.entity.DepartmentCredential;
import ke.boxofart.erp.entity.Developer;
import ke.boxofart.erp.repository.AuthAuditLogRepository;
import ke.boxofart.erp.repository.DepartmentCredentialRepository;
import ke.boxofart.erp.repository.DepartmentRepository;
import ke.boxofart.erp.repository.DeveloperRepository;

@Configuration
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final DepartmentRepository departmentRepository;
    private final DepartmentCredentialRepository credentialRepository;
    private final DeveloperRepository developerRepository;
    private final AuthAuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final String initialDeveloperPassword;
    private final String initialDepartmentPassword;

    public DataInitializer(DepartmentRepository departmentRepository,
                           DepartmentCredentialRepository credentialRepository,
                           DeveloperRepository developerRepository,
                           AuthAuditLogRepository auditLogRepository,
                           PasswordEncoder passwordEncoder,
                           @Value("${BOX_OF_ART_DEVELOPER_INITIAL_PASSWORD:}") String initialDeveloperPassword,
                           @Value("${BOX_OF_ART_DEPARTMENT_INITIAL_PASSWORD:12345!}") String initialDepartmentPassword) {
        this.departmentRepository = departmentRepository;
        this.credentialRepository = credentialRepository;
        this.developerRepository = developerRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.initialDeveloperPassword = initialDeveloperPassword;
        this.initialDepartmentPassword = initialDepartmentPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        initDeveloper();
        initDepartments();
    }

    private void initDeveloper() {
        if (!developerRepository.existsByUsernameIgnoreCase("boxofart.developer")) {
            String password = initialDeveloperPassword;
            if (password == null || password.isBlank()) {
                password = "Developer@2026";
                log.warn("BOX_OF_ART_DEVELOPER_INITIAL_PASSWORD not set; using default dev password for 'boxofart.developer'. Change it after first login.");
            }
            if (password.length() < 8) {
                throw new IllegalStateException(
                        "Developer initial password must be at least 8 characters long.");
            }

            Developer developer = new Developer(
                    "boxofart.developer",
                    passwordEncoder.encode(password),
                    "Authorized Lead Developer",
                    "lead.developer@boxofart.ac.ke"
            );
            developerRepository.save(developer);
            log.info("Initialized developer account: boxofart.developer");
        }
    }

    private void initDepartments() {
        createDeptIfNotExists(
                "ICT Department",
                "ICT",
                "Eng. Jane Mwende",
                "hod.ict@boxofart.ac.ke"
        );

        createDeptIfNotExists(
                "Finance Department",
                "FIN",
                "Dr. Peter Kamau",
                "hod.finance@boxofart.ac.ke"
        );

        createDeptIfNotExists(
                "Research and Strategy Department",
                "RSD",
                "Dr. Samuel Otieno",
                "hod.research@boxofart.ac.ke"
        );

        createDeptIfNotExists(
                "Supply Chain Department",
                "SCD",
                "Mr. David Kimani",
                "hod.supplychain@boxofart.ac.ke"
        );

        createDeptIfNotExists(
                "Human Resource Department",
                "HRD",
                "Dr. Sarah Wanjiku",
                "hod.hr@boxofart.ac.ke"
        );

        createDeptIfNotExists(
                "Marketing Department",
                "MKT",
                "Ms. Caroline Achieng",
                "hod.marketing@boxofart.ac.ke"
        );

        createDeptIfNotExists(
                "Corporation Secretary and Legal Department",
                "CSL",
                "Mr. Joseph Mutua",
                "hod.legal@boxofart.ac.ke"
        );

        createDeptIfNotExists(
                "Fund Management Department",
                "FMD",
                "Dr. Alice Njoroge",
                "hod.fundmanagement@boxofart.ac.ke"
        );
    }

    private void createDeptIfNotExists(String name, String code, String hodName, String hodEmail) {
        Department department = departmentRepository.findByNameIgnoreCase(name).orElse(null);

        if (department == null) {
            department = new Department(name, code, hodName, hodEmail);
            departmentRepository.save(department);

            auditLogRepository.save(new AuthAuditLog(
                    name,
                    "SYSTEM_INIT",
                    "DEPARTMENT_PROVISIONED",
                    "SUCCESS",
                    "127.0.0.1",
                    "System Boot",
                    "Department provisioned; credentials must be set by an authorized developer."
            ));

            log.info("Provisioned department '{}' with HOD <{}>", name, hodEmail);
        }

        ensureDepartmentCredential(department);
    }

    private void ensureDepartmentCredential(Department department) {
        String password = (initialDepartmentPassword == null || initialDepartmentPassword.isBlank())
                ? "12345!" : initialDepartmentPassword;
        String passwordHash = passwordEncoder.encode(password);

        DepartmentCredential credential = credentialRepository.findByDepartment(department)
                .orElseGet(() -> new DepartmentCredential(department, passwordHash));
        credential.setPasswordHash(passwordHash);
        credential.setFailedLoginAttempts(0);
        credential.setLocked(false);
        credential.setLockedAt(null);
        credentialRepository.save(credential);
        log.info("Configured department '{}' password from startup setting.", department.getName());
    }
}