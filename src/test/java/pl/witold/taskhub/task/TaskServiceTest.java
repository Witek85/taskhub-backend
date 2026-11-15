package pl.witold.taskhub.task;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.witold.taskhub.tag.TagRepository;
import pl.witold.taskhub.task.dto.CreateTaskRequest;
import pl.witold.taskhub.task.dto.TaskResponse;
import pl.witold.taskhub.tenant.Tenant;
import pl.witold.taskhub.user.CurrentUserService;
import pl.witold.taskhub.user.User;
import pl.witold.taskhub.user.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private TagRepository tagRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private TaskAuthorizationService authorizationService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TaskService taskService;

    @Test
    void getById_shouldReturnTaskWhenExists() {

        // given
        Tenant tenant = mock(Tenant.class);
        User user = mock(User.class);

        when(user.getId()).thenReturn(2L);
        when(user.getUsername()).thenReturn("user1");

        Task task = new Task(
                "Learn JUnit",
                "Write first unit test",
                TaskPriority.HIGH
        );

        task.setOwnership(tenant, user);
        task.assignTo(user);

        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        when(currentUserService.getCurrentUser())
                .thenReturn(user);

        // when
        TaskResponse result = taskService.getById(1L);

        // then
        assertThat(result.name()).isEqualTo("Learn JUnit");
        assertThat(result.description()).isEqualTo("Write first unit test");
        assertThat(result.priority()).isEqualTo(TaskPriority.HIGH);
        assertThat(result.status()).isEqualTo(TaskStatus.NEW);

        verify(authorizationService).requireView(task, user);
    }

    @Test
    void getById_shouldThrowWhenTaskDoesNotExist() {
        when(taskRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getById(99L))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessage("Task not found: 99");
    }

    @Test
    void create_shouldSaveTask() {

        // given
        Tenant tenant = mock(Tenant.class);
        User user = mock(User.class);

        when(tenant.getId()).thenReturn(1L);

        when(user.getId()).thenReturn(2L);
        when(user.getUsername()).thenReturn("user1");
        when(user.getTenant()).thenReturn(tenant);

        when(currentUserService.getCurrentUser())
                .thenReturn(user);

        CreateTaskRequest request = new CreateTaskRequest(
                "Learn Mockito",
                "Understand repository mocks",
                TaskPriority.HIGH,
                List.of(),
                null
        );

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // when
        TaskResponse result = taskService.create(request);

        // then
        assertThat(result.name()).isEqualTo("Learn Mockito");
        assertThat(result.description()).isEqualTo("Understand repository mocks");
        assertThat(result.priority()).isEqualTo(TaskPriority.HIGH);
        assertThat(result.status()).isEqualTo(TaskStatus.NEW);

        // Nowe pola
        assertThat(result.tenantId()).isEqualTo(1L);
        assertThat(result.createdBy().id()).isEqualTo(2L);
        assertThat(result.assignedTo().id()).isEqualTo(2L);

        verify(taskRepository).save(any(Task.class));
    }

    @Test
    void delete_shouldDeleteExistingTask() {

        // given
        Tenant tenant = mock(Tenant.class);
        User user = mock(User.class);

        Task task = new Task(
                "Task to delete",
                "Description",
                TaskPriority.LOW
        );

        task.setOwnership(tenant, user);
        task.assignTo(user);

        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        when(currentUserService.getCurrentUser())
                .thenReturn(user);

        // when
        taskService.delete(1L);

        // then
        verify(authorizationService).requireView(task, user);
        verify(authorizationService).requireDelete(task, user);
        verify(taskRepository).delete(task);
    }
}