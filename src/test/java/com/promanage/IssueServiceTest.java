package com.promanage;

import com.promanage.config.tenant.TenantContext;
import com.promanage.dto.request.CreateIssueRequest;
import com.promanage.dto.response.IssueResponse;
import com.promanage.entity.*;
import com.promanage.exception.BusinessException;
import com.promanage.exception.ResourceNotFoundException;
import com.promanage.repository.*;
import com.promanage.service.impl.ActivityLogServiceImpl;
import com.promanage.service.impl.IssueServiceImpl;
import com.promanage.util.IssueMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IssueServiceTest {

    @InjectMocks IssueServiceImpl issueService;

    @Mock IssueRepository issueRepository;
    @Mock ProjectRepository projectRepository;
    @Mock UserRepository userRepository;
    @Mock WorkflowStatusRepository statusRepository;
    @Mock WorkflowTransitionRepository transitionRepository;
    @Mock ActivityLogServiceImpl activityLogService;
    @Mock IssueMapper issueMapper;
    @Mock KafkaTemplate<String, Object> kafkaTemplate;

    private UUID tenantId;
    private UUID projectId;
    private UUID userId;
    private Tenant tenant;
    private Project project;
    private User reporter;

    @BeforeEach
    void setup() {
        tenantId  = UUID.randomUUID();
        projectId = UUID.randomUUID();
        userId    = UUID.randomUUID();

        tenant = new Tenant();
        tenant.setId(tenantId);
        tenant.setSlug("test");
        tenant.setName("Test");

        reporter = new User();
        reporter.setId(userId);
        reporter.setEmail("reporter@test.com");
        reporter.setUsername("reporter");
        reporter.setTenant(tenant);

        project = new Project();
        project.setId(projectId);
        project.setKey("TEST");
        project.setName("Test Project");
        project.setTenant(tenant);
        project.setOwner(reporter);
        project.setArchived(false);

        TenantContext.setTenantId(tenantId.toString());
    }

    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void create_shouldSucceed_withValidRequest() {
        // Arrange
        CreateIssueRequest req = new CreateIssueRequest();
        req.setProjectId(projectId);
        req.setTitle("Fix login bug");
        req.setType(Issue.IssueType.BUG);
        req.setPriority(Issue.Priority.HIGH);

        when(projectRepository.findByIdAndTenantId(projectId, tenantId))
            .thenReturn(Optional.of(project));
        when(userRepository.getReferenceById(userId)).thenReturn(reporter);
        when(issueRepository.maxIssueNumber(projectId)).thenReturn(5L);

        Issue savedIssue = Issue.builder()
            .tenant(tenant).project(project)
            .issueNumber(6L).key("TEST-6")
            .title("Fix login bug")
            .type(Issue.IssueType.BUG)
            .priority(Issue.Priority.HIGH)
            .reporter(reporter)
            .build();
        savedIssue.setId(UUID.randomUUID());
        when(issueRepository.save(any(Issue.class))).thenReturn(savedIssue);

        IssueResponse expectedResponse = IssueResponse.builder()
            .key("TEST-6").title("Fix login bug").build();
        when(issueMapper.toResponse(savedIssue)).thenReturn(expectedResponse);

        // Act
        IssueResponse result = issueService.create(req, userId);

        // Assert
        assertThat(result.getKey()).isEqualTo("TEST-6");
        assertThat(result.getTitle()).isEqualTo("Fix login bug");
        verify(issueRepository).save(any(Issue.class));
        verify(kafkaTemplate).send(anyString(), anyString(), any());
    }

    @Test
    void create_shouldThrow_whenProjectNotFound() {
        CreateIssueRequest req = new CreateIssueRequest();
        req.setProjectId(projectId);
        req.setTitle("Some issue");
        req.setType(Issue.IssueType.TASK);

        when(projectRepository.findByIdAndTenantId(projectId, tenantId))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> issueService.create(req, userId))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("Project not found");
    }

    @Test
    void create_shouldThrow_whenProjectArchived() {
        project.setArchived(true);
        CreateIssueRequest req = new CreateIssueRequest();
        req.setProjectId(projectId);
        req.setTitle("Some issue");
        req.setType(Issue.IssueType.TASK);

        when(projectRepository.findByIdAndTenantId(projectId, tenantId))
            .thenReturn(Optional.of(project));

        assertThatThrownBy(() -> issueService.create(req, userId))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("archived");
    }

    @Test
    void getByKey_shouldThrow_whenKeyNotFound() {
        when(issueRepository.findByTenantIdAndKey(tenantId, "TEST-999"))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> issueService.getByKey("TEST-999"))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void delete_shouldSoftDelete_bySettingArchivedTrue() {
        UUID issueId = UUID.randomUUID();
        Issue issue = Issue.builder()
            .tenant(tenant).project(project)
            .key("TEST-1").title("Test").archived(false)
            .reporter(reporter)
            .build();

        when(issueRepository.findByIdAndTenantId(issueId, tenantId))
            .thenReturn(Optional.of(issue));
        when(issueRepository.save(any())).thenReturn(issue);

        issueService.delete(issueId, tenantId, userId);

        assertThat(issue.isArchived()).isTrue();
        verify(issueRepository).save(issue);
        verify(activityLogService).log(eq(tenantId), eq("ISSUE"), eq(issueId),
            eq(userId), eq("DELETED"), isNull(), isNull(), isNull());
    }
}
