package com.calderbridge.banking.support;

import com.calderbridge.banking.auth.BankPrincipal;
import com.calderbridge.banking.support.SupportService.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/** Customer endpoints live under /api/me (USER), staff endpoints under /api/admin (ADMIN) - see SecurityConfig. */
@Validated
@RestController
public class SupportController {
    public record SendRequest(@NotBlank @Size(max = 1000) String body) {}

    private final SupportService service;

    public SupportController(SupportService service) { this.service = service; }

    @GetMapping("/api/me/support")
    public CustomerThread myThread(@AuthenticationPrincipal BankPrincipal me, @RequestParam(defaultValue = "0") @Min(0) long after) {
        return service.customerThread(me.customerId(), after);
    }

    @PostMapping("/api/me/support/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageView send(@AuthenticationPrincipal BankPrincipal me, @Valid @RequestBody SendRequest req) {
        return service.customerSend(me.customerId(), req.body());
    }

    @PostMapping("/api/me/support/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void close(@AuthenticationPrincipal BankPrincipal me) { service.customerClose(me.customerId()); }

    @GetMapping("/api/admin/support/conversations")
    public List<InboxItem> inbox(@RequestParam(required = false) SupportConversation.Status status) {
        return service.inbox(status);
    }

    @GetMapping("/api/admin/support/conversations/{id}")
    public AdminThread thread(@PathVariable Long id, @RequestParam(defaultValue = "0") @Min(0) long after) {
        return service.adminThread(id, after);
    }

    @PostMapping("/api/admin/support/conversations/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageView reply(@AuthenticationPrincipal BankPrincipal admin, @PathVariable Long id, @Valid @RequestBody SendRequest req) {
        return service.adminSend(id, admin.getUsername(), req.body());
    }

    @PostMapping("/api/admin/support/conversations/{id}/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void adminClose(@PathVariable Long id) { service.adminClose(id); }
}
