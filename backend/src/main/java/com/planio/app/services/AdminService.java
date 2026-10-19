package com.planio.app.services;

import com.planio.app.dto.AdminInfoDTO;
import com.planio.app.dto.UserDTO;
import com.planio.app.entity.*;
import com.planio.app.exceptions.AccessDeniedException;
import com.planio.app.exceptions.ObjectNotFoundException;
import com.planio.app.repositories.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminService {

    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;
    private final BoardRepository boardRepository;
    private final TaskRepository taskRepository;
    private final TaskActivityService taskActivityService;
    private final CommentRepository commentRepository;
    private final TaskActivityRepository taskActivityRepository;
    private final NotificationRepository notificationRepository;

    @Transactional(readOnly = true)
    public Page<UserDTO> getUsers(String search, Roles role, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or page size");
        }

        String term = search == null ? "" : search.trim();

        if (term.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search cannot exceed 255 characters");
        }

        PageRequest pageable = PageRequest.of(page, size, Sort.by("id").ascending()
        );

        return userRepository.searchUsers(term, role, pageable).map(this::mapToDTO);
    }

    @Transactional(readOnly = true)
    public AdminInfoDTO getStats() {
        return new AdminInfoDTO(
                userRepository.count(),
                boardRepository.count(),
                taskRepository.count(),
                taskRepository.countByDueDateBeforeAndStatusIn(
                        LocalDate.now(),
                        List.of(TaskStatus.TODO, TaskStatus.IN_PROGRESS)
                )
        );
    }

    @Transactional
    public UserDTO updateRole(Long userId, Roles newRole) {
        List<User> admins = userRepository.findAdminsForUpdate();
        User currentUser = currentUserService.getCurrentUser();

        if (admins.stream().noneMatch(admin -> admin.getId().equals(currentUser.getId()))) {
            throw new AccessDeniedException("Administrator access is required");
        }

        User user = userRepository.findById(userId).orElseThrow(() -> new ObjectNotFoundException("User", userId)
        );

        if (currentUser.getId().equals(userId) && newRole == Roles.USER) {
            throw new AccessDeniedException("You cannot remove your own admin role");
        }

        if (user.getRole() == Roles.ADMIN && newRole == Roles.USER && admins.size() <= 1) {
            throw new AccessDeniedException("Cannot remove the last admin");
        }

        Roles oldRole = user.getRole();

        user.setRole(newRole);
        User savedUser = userRepository.save(user);

        log.info("Admin {} changed user {} role from {} to {}", currentUser.getId(), userId, oldRole, newRole);

        return mapToDTO(savedUser);
    }

    @Transactional
    public void deleteUser(Long userId, String confirmEmail) {
        List<User> admins = userRepository.findAdminsForUpdate();
        User currentUser = currentUserService.getCurrentUser();

        if (admins.stream().noneMatch(admin -> admin.getId().equals(currentUser.getId()))) {
            throw new AccessDeniedException("Administrator access is required");
        }

        User user = userRepository.findById(userId).orElseThrow(() -> new ObjectNotFoundException("User", userId));

        if (currentUser.getId().equals(userId)) {
            throw new AccessDeniedException("You cannot delete your own account");
        }

        if (user.getRole() == Roles.ADMIN && admins.size() <= 1) {
            throw new AccessDeniedException("Cannot delete the last admin");
        }

        if (confirmEmail == null || !user.getEmail().equals(confirmEmail.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter the user's exact email to confirm deletion");
        }

        if (boardRepository.existsByOwner_Id(userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This user owns boards. Their boards must be removed before deleting");
        }

        try {
            List<Board> boards = boardRepository.findAccessibleBoards(user);

            for (Board board : boards) {
                board.getParticipants().removeIf(participant -> participant.getId().equals(userId));
            }

            List<Task> tasks = taskRepository.findByAssignedUser_Id(userId);

            for (Task task : tasks) {
                taskActivityService.record(task, currentUser, ActivityType.ASSIGNEE_CHANGED, user.getUsername(), null);
                task.setAssignedUser(null);
            }

            commentRepository.deleteByUser_Id(userId);
            taskActivityRepository.detachUser(userId);
            notificationRepository.deleteByUser_Id(userId);

            userRepository.delete(user);
            userRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The user still has related data. Refresh and try again", e);
        }

        log.info("Admin {} deleted user {}", currentUser.getId(), userId);
    }

    private UserDTO mapToDTO(User user) {
        UserDTO dto = new UserDTO();

        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole());

        return dto;
    }
}
