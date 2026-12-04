package com.stride.fitness.api;

import com.stride.fitness.persistence.FitnessAccountEntity;
import com.stride.fitness.security.RegistrationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthApiController {
    public record Credentials(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank String password
    ) {}
    public record AccountView(String email) {}
    public record CsrfView(String token) {}

    private final RegistrationService registrationService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public AuthApiController(
        RegistrationService registrationService,
        AuthenticationManager authenticationManager,
        SecurityContextRepository securityContextRepository
    ) {
        this.registrationService = registrationService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/csrf")
    public CsrfView csrf(CsrfToken csrfToken) {
        return new CsrfView(csrfToken.getToken());
    }

    @PostMapping("/register")
    public ResponseEntity<AccountView> register(@Valid @RequestBody Credentials credentials) {
        FitnessAccountEntity account = registrationService.register(credentials.email(), credentials.password());
        return ResponseEntity.status(HttpStatus.CREATED).body(new AccountView(account.getEmail()));
    }

    @PostMapping("/login")
    public AccountView login(
        @Valid @RequestBody Credentials credentials,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        Authentication authentication = authenticationManager.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated(
                credentials.email().trim(), credentials.password()));
        request.getSession(true);
        request.changeSessionId();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        FitnessAccountEntity account = (FitnessAccountEntity) authentication.getPrincipal();
        return new AccountView(account.getEmail());
    }

    @GetMapping("/me")
    public ResponseEntity<AccountView> currentAccount(
        @AuthenticationPrincipal FitnessAccountEntity account
    ) {
        if (account == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new AccountView(null));
        }
        return ResponseEntity.ok(new AccountView(account.getEmail()));
    }
}
