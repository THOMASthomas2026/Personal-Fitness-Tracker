package com.stride.fitness.api;

import com.stride.fitness.persistence.AccountRole;
import com.stride.fitness.persistence.AccountStatus;
import com.stride.fitness.persistence.FitnessAccountEntity;
import com.stride.fitness.service.AdminService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Validated
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    public record StatusRequest(@NotNull AccountStatus status) {}

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/overview")
    public AdminService.OverviewView overview() {
        return adminService.overview();
    }

    @GetMapping("/users")
    public AdminPage<AdminUserRow> users(
        @RequestParam(defaultValue = "") String q,
        @RequestParam(required = false) AccountRole role,
        @RequestParam(required = false) AccountStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(defaultValue = "createdAt") String sort,
        @RequestParam(defaultValue = "desc") String direction
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative and size between 1 and 100.");
        }
        if (!"createdAt".equals(sort)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Users can only be sorted by registration date.");
        }
        Sort.Direction sortDirection;
        try {
            sortDirection = Sort.Direction.fromString(direction.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sort direction must be asc or desc.");
        }
        Sort sortByRegistration = Sort.by(sortDirection, "createdAt")
            .and(Sort.by(sortDirection, "id"));
        Pageable pageable = PageRequest.of(page, size, sortByRegistration);
        return AdminPage.from(adminService.users(q, role, status, pageable));
    }

    @GetMapping("/users/{id}")
    public AdminUserRow user(@PathVariable long id) {
        return adminService.user(id);
    }

    @PatchMapping("/users/{id}/status")
    public AdminUserRow updateStatus(
        @PathVariable long id,
        @Valid @RequestBody StatusRequest request,
        @AuthenticationPrincipal FitnessAccountEntity actor
    ) {
        return adminService.updateStatus(actor.getId(), actor.getEmail(), id, request.status());
    }

    @GetMapping("/audit")
    public AdminPage<AdminService.AdminAuditView> audit(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative and size between 1 and 100.");
        }
        return AdminPage.from(adminService.audit(PageRequest.of(page, size)));
    }
}
