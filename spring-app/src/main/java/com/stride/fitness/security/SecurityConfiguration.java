package com.stride.fitness.security;

import com.stride.fitness.persistence.FitnessAccountRepository;
import com.stride.fitness.persistence.AccountRole;
import com.stride.fitness.persistence.AccountStatus;
import com.stride.fitness.persistence.FitnessAccountEntity;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {
    @Bean
    UserDetailsService userDetailsService(FitnessAccountRepository accountRepository) {
        return email -> accountRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new UsernameNotFoundException("Account not found."));
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    DaoAuthenticationProvider authenticationProvider(
        UserDetailsService userDetailsService,
        PasswordEncoder passwordEncoder
    ) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        DaoAuthenticationProvider authenticationProvider,
        SecurityContextRepository securityContextRepository,
        FitnessAccountRepository accountRepository,
        @Value("${stride.cookies.secure:false}") boolean secureCookies
    ) throws Exception {
        CookieCsrfTokenRepository csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepository.setCookieCustomizer(cookie -> cookie.path("/").sameSite("Lax").secure(secureCookies));

        http
            .authenticationProvider(authenticationProvider)
            .securityContext(context -> context.securityContextRepository(securityContextRepository))
            .csrf(csrf -> csrf
                .csrfTokenRepository(csrfRepository)
                .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler()))
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/admin", "/admin.html", "/api/admin/**")
                    .access(adminAccountAccess(accountRepository))
                .requestMatchers(
                    "/", "/index.html", "/login.html", "/register.html",
                    "/favicon.ico", "/css/**", "/js/**",
                    "/api/health", "/api/exercises", "/api/auth/csrf",
                    "/api/auth/register", "/api/auth/login"
                ).permitAll()
                .requestMatchers("/api/**").access(activeAccountAccess(accountRepository))
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .anyRequest().authenticated()
            )
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, exception) -> {
                    response.setStatus(org.springframework.http.HttpStatus.UNAUTHORIZED.value());
                    response.setContentType("application/json");
                    response.getWriter().write("{\"error\":\"Authentication required.\"}");
                })
            )
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID", "SESSION", "XSRF-TOKEN")
                .logoutSuccessHandler((request, response, authentication) -> response.setStatus(204))
            );
        return http.build();
    }

    private static AuthorizationManager<RequestAuthorizationContext> adminAccountAccess(
        FitnessAccountRepository accountRepository
    ) {
        return (authentication, context) -> {
            FitnessAccountEntity account = activeAccount(authentication.get(), context.getRequest(), accountRepository);
            return new AuthorizationDecision(account != null && account.getRole() == AccountRole.ADMIN);
        };
    }

    private static AuthorizationManager<RequestAuthorizationContext> activeAccountAccess(
        FitnessAccountRepository accountRepository
    ) {
        return (authentication, context) ->
            new AuthorizationDecision(activeAccount(authentication.get(), context.getRequest(), accountRepository) != null);
    }

    private static FitnessAccountEntity activeAccount(
        Authentication authentication,
        HttpServletRequest request,
        FitnessAccountRepository accountRepository
    ) {
        if (authentication == null
            || !authentication.isAuthenticated()
            || !(authentication.getPrincipal() instanceof FitnessAccountEntity principal)) {
            return null;
        }
        FitnessAccountEntity current = accountRepository.findById(principal.getId()).orElse(null);
        if (current == null || current.getStatus() != AccountStatus.ACTIVE) {
            SecurityContextHolder.clearContext();
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            return null;
        }
        return current;
    }
}
