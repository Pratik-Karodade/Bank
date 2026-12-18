package com.calderbridge.banking.chatbot;

import com.calderbridge.banking.auth.BankPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/me/chatbot")
public class ChatbotController {
    public record Ask(@NotBlank @Size(max = 500) String message) {}

    private final ChatbotService bot;

    public ChatbotController(ChatbotService bot) { this.bot = bot; }

    @PostMapping
    public ChatbotService.Reply ask(@AuthenticationPrincipal BankPrincipal me, @Valid @RequestBody Ask req) {
        return bot.reply(me.customerId(), req.message());
    }
}
