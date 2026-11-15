package pl.witold.taskhub.task;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import pl.witold.taskhub.tenant.Tenant;
import pl.witold.taskhub.user.Role;
import pl.witold.taskhub.user.User;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class TaskAuthorizationServiceTest {

    private TaskAuthorizationService authorizationService;

    private User admin;
    private User user1;
    private User user2;
    private User adminTenant2;

    private Task user1Task;
    private Task user2Task;
    private Task tenant2Task;

    @BeforeEach
    void setUp() {
        authorizationService = new TaskAuthorizationService();

        Tenant tenant1 = tenant(1L);
        Tenant tenant2 = tenant(2L);

        admin = user(1L, Role.ADMIN, tenant1);
        user1 = user(2L, Role.USER, tenant1);
        user2 = user(3L, Role.USER, tenant1);
        adminTenant2 = user(4L, Role.ADMIN, tenant2);

        user1Task = task(10L, tenant1, user1, user1);
        user2Task = task(20L, tenant1, user2, user2);
        tenant2Task = task(30L, tenant2, adminTenant2, adminTenant2);
    }

    @Test
    void shouldAllowUserToViewOwnTask() {
        assertThat(authorizationService.canView(user1Task, user1))
                .isTrue();
    }

    @Test
    void shouldNotAllowUserToViewAnotherUsersTask() {
        assertThat(authorizationService.canView(user2Task, user1))
                .isFalse();
    }

    @Test
    void shouldAllowAdminToViewAllTasksWithinTenant() {
        assertThat(authorizationService.canView(user1Task, admin))
                .isTrue();

        assertThat(authorizationService.canView(user2Task, admin))
                .isTrue();
    }

    @Test
    void shouldNotAllowAdminToViewAnotherTenantsTask() {
        assertThat(authorizationService.canView(tenant2Task, admin))
                .isFalse();
    }

    @Test
    void shouldAllowUserToEditOwnTask() {
        assertThat(authorizationService.canEdit(user1Task, user1))
                .isTrue();
    }

    @Test
    void shouldNotAllowUserToEditAnotherUsersTask() {
        assertThat(authorizationService.canEdit(user2Task, user1))
                .isFalse();
    }

    @Test
    void shouldNotAllowUserToEditAnotherTenantsTask() {
        assertThat(authorizationService.canEdit(tenant2Task, user1))
                .isFalse();
    }

    @Test
    void shouldAllowUserToDeleteOwnTask() {
        assertThat(authorizationService.canDelete(user1Task, user1))
                .isTrue();
    }

    @Test
    void shouldNotAllowUserToDeleteAnotherUsersTask() {
        assertThat(authorizationService.canDelete(user2Task, user1))
                .isFalse();
    }

    @Test
    void shouldAllowAdminToDeleteTaskWithinTenant() {
        assertThat(authorizationService.canDelete(user1Task, admin))
                .isTrue();
    }

    @Test
    void shouldNotAllowAdminToDeleteAnotherTenantsTask() {
        assertThat(authorizationService.canDelete(tenant2Task, admin))
                .isFalse();
    }

    @Test
    void shouldAllowOnlyAdminToAssignTasks() {
        assertThat(authorizationService.canAssign(user1Task, admin))
                .isTrue();

        assertThat(authorizationService.canAssign(user1Task, user1))
                .isFalse();
    }

    @Test
    void shouldNotAllowAdminToAssignTaskFromAnotherTenant() {
        assertThat(authorizationService.canAssign(tenant2Task, admin))
                .isFalse();
    }

    @Test
    void shouldThrow404WhenUserCannotViewTask() {
        assertThatThrownBy(() ->
                authorizationService.requireView(user2Task, user1)
        ).isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void shouldThrow404WhenTaskBelongsToAnotherTenant() {
        assertThatThrownBy(() ->
                authorizationService.requireView(tenant2Task, admin)
        ).isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void shouldThrow403WhenUserCanViewButCannotDeleteTask() {
        Task assignedTask = task(
                40L,
                user1.getTenant(),
                admin,
                user1
        );

        assertThat(authorizationService.canView(assignedTask, user1))
                .isTrue();

        assertThat(authorizationService.canDelete(assignedTask, user1))
                .isFalse();

        assertThatThrownBy(() ->
                authorizationService.requireDelete(assignedTask, user1)
        )
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> {
                    ResponseStatusException responseException =
                            (ResponseStatusException) exception;

                    assertThat(responseException.getStatusCode().value())
                            .isEqualTo(403);
                });
    }

    @Test
    void shouldReturn404BeforeCheckingDeletePermission() {
        assertThatThrownBy(() ->
                authorizationService.requireDelete(tenant2Task, user1)
        ).isInstanceOf(TaskNotFoundException.class);
    }

    private Tenant tenant(Long id) {
        Tenant tenant = mock(Tenant.class);

        lenient().when(tenant.getId()).thenReturn(id);

        return tenant;
    }

    private User user(Long id, Role role, Tenant tenant) {
        User user = mock(User.class);

        lenient().when(user.getId()).thenReturn(id);
        lenient().when(user.getRole()).thenReturn(role);
        lenient().when(user.getTenant()).thenReturn(tenant);

        return user;
    }

    private Task task(
            Long id,
            Tenant tenant,
            User createdBy,
            User assignedTo
    ) {
        Task task = mock(Task.class);

        lenient().when(task.getId()).thenReturn(id);
        lenient().when(task.getTenant()).thenReturn(tenant);
        lenient().when(task.getCreatedBy()).thenReturn(createdBy);
        lenient().when(task.getAssignedTo()).thenReturn(assignedTo);

        return task;
    }
}