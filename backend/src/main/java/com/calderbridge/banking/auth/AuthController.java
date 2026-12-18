package com.calderbridge.banking.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.*;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    public record LoginRequest(@NotBlank @Size(max = 40) String username,
                               @NotBlank @Size(max = 200) String password,
                               @NotNull Role role) {}

    private final AuthenticationManager authManager;
    private final LoginAttemptLimiter limiter;
    private final com.calderbridge.banking.onboarding.repository.CustomerRepository customers;
    private final HttpSessionSecurityContextRepository contextRepo = new HttpSessionSecurityContextRepository();

    public AuthController(AuthenticationManager authManager, LoginAttemptLimiter limiter,
                          com.calderbridge.banking.onboarding.repository.CustomerRepository customers) {
        this.authManager = authManager;
        this.limiter = limiter;
        this.customers = customers;
    }

    /**
     * One endpoint, two login modes. The caller states which portal they use (USER or ADMIN); the account's
     * stored role must match, otherwise the answer is the same generic 401 as a wrong password.
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest req, HttpServletRequest request,
                                   HttpServletResponse response) {
        if (limiter.isBlocked(req.username())) {
            return error(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS", "Too many failed attempts. Try again later.");
        }
        Authentication auth;
        try {
            auth = authManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(req.username(), req.password()));
        } catch (AuthenticationException e) {
            limiter.failed(req.username());
            return invalid();
        }
        BankPrincipal p = (BankPrincipal) auth.getPrincipal();
        if (p.role() != req.role()) {
            limiter.failed(req.username());
            return invalid();
        }
        limiter.succeeded(req.username());
        if (request.getSession(false) != null) request.changeSessionId(); // prevent session fixation
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
        contextRepo.saveContext(ctx, request, response);
        return ResponseEntity.ok(describe(p));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@org.springframework.security.core.annotation.AuthenticationPrincipal Object principal) {
        if (principal instanceof BankPrincipal p) return ResponseEntity.ok(describe(p));
        return error(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Not logged in");
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response, Authentication auth) {
        new SecurityContextLogoutHandler().logout(request, response, auth);
        return ResponseEntity.noContent().build();
    }

    private Map<String, Object> describe(BankPrincipal p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("username", p.getUsername());
        m.put("role", p.role());
        if (p.customerId() != null) {
            customers.findById(p.customerId()).ifPresent(c -> {
                m.put("customerRef", c.getCustomerRef());
                m.put("displayName", c.getFirstName() + " " + c.getLastName());
            });
        } else {
            m.put("displayName", "Administrator");
        }
        return m;
    }

    private ResponseEntity<?> invalid() {
        return error(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid username or password");
    }

    private ResponseEntity<Map<String, Object>> error(HttpStatus s, String code, String msg) {
        return ResponseEntity.status(s).body(Map.of("error", code, "message", msg));
    }
}
