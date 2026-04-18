package com.promanage.config;

import com.promanage.entity.*;
import com.promanage.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Slf4j
@Configuration
@Profile("dev")  // Only runs in dev profile
@RequiredArgsConstructor
public class DataLoader {

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final ProjectRepository projectRepository;
    private final WorkflowRepository workflowRepository;
    private final WorkflowStatusRepository workflowStatusRepository;
    private final PasswordEncoder passwordEncoder;

    @Bean
    @Transactional
    public CommandLineRunner seedData() {
        return args -> {
            if (tenantRepository.count() > 0) {
                log.info("Data already seeded, skipping.");
                return;
            }

            log.info("Seeding development data...");

            // ── Tenant ───────────────────────────────────────────────────────
            Tenant tenant = tenantRepository.save(Tenant.builder()
                .slug("acme")
                .name("ACME Corporation")
                .plan(Tenant.TenantPlan.PRO)
                .build());

            // ── Roles ────────────────────────────────────────────────────────
            Role adminRole = roleRepository.save(Role.builder()
                .tenant(tenant).name("ADMIN").systemRole(true).build());

            Role memberRole = roleRepository.save(Role.builder()
                .tenant(tenant).name("MEMBER").systemRole(true).build());

            Role viewerRole = roleRepository.save(Role.builder()
                .tenant(tenant).name("VIEWER").systemRole(true).build());

            // ── Users ─────────────────────────────────────────────────────────
            User adminUser = userRepository.save(User.builder()
                .tenant(tenant)
                .email("admin@acme.com")
                .username("admin")
                .passwordHash(passwordEncoder.encode("Admin1234!"))
                .fullName("Admin User")
                .emailVerified(true)
                .roles(Set.of(adminRole))
                .build());

            User devUser = userRepository.save(User.builder()
                .tenant(tenant)
                .email("dev@acme.com")
                .username("developer")
                .passwordHash(passwordEncoder.encode("Dev1234!"))
                .fullName("Dev User")
                .emailVerified(true)
                .roles(Set.of(memberRole))
                .build());

            // ── Workflow ──────────────────────────────────────────────────────
            Workflow workflow = workflowRepository.save(Workflow.builder()
                .tenant(tenant)
                .name("Default Workflow")
                .build());

            WorkflowStatus todo = workflowStatusRepository.save(WorkflowStatus.builder()
                .workflow(workflow).name("To Do").color("#DFE1E6")
                .category(WorkflowStatus.StatusCategory.TODO)
                .position(0).initial(true).build());

            WorkflowStatus inProgress = workflowStatusRepository.save(WorkflowStatus.builder()
                .workflow(workflow).name("In Progress").color("#0052CC")
                .category(WorkflowStatus.StatusCategory.IN_PROGRESS)
                .position(1).build());

            WorkflowStatus inReview = workflowStatusRepository.save(WorkflowStatus.builder()
                .workflow(workflow).name("In Review").color("#FF8B00")
                .category(WorkflowStatus.StatusCategory.IN_PROGRESS)
                .position(2).build());

            WorkflowStatus done = workflowStatusRepository.save(WorkflowStatus.builder()
                .workflow(workflow).name("Done").color("#00875A")
                .category(WorkflowStatus.StatusCategory.DONE)
                .position(3).finalStatus(true).build());

            // ── Project ───────────────────────────────────────────────────────
            Project project = projectRepository.save(Project.builder()
                .tenant(tenant)
                .key("DEMO")
                .name("Demo Project")
                .description("Sample project for development and testing")
                .visibility(Project.Visibility.INTERNAL)
                .owner(adminUser)
                .defaultAssignee(devUser)
                .build());

            log.info("✅ Seed complete. Tenant: acme, Admin: admin@acme.com / Admin1234!");
        };
    }
}
