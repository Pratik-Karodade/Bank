package com.calderbridge.banking;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"bank.security.admin-password=Admin-pw-for-tests-1", "bank.security.demo-user-password=User-pw-for-tests-1", "bank.security.simple-demo-logins=false"})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class HistoryChatbotSupportTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private MockHttpSession login(String user, String pw, String role) throws Exception {
        var res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\",\"role\":\"%s\"}".formatted(user, pw, role)))
                .andExpect(status().isOk()).andReturn();
        return (MockHttpSession) res.getRequest().getSession(false);
    }
    private MockHttpSession user(String n) throws Exception { return login(n, "User-pw-for-tests-1", "USER"); }
    private MockHttpSession admin() throws Exception { return login("admin", "Admin-pw-for-tests-1", "ADMIN"); }

    private void send(MockHttpSession s, String url, String body) throws Exception {
        mvc.perform(post(url).with(csrf()).session(s).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().is2xxSuccessful());
    }

    // ---- history ----

    @Test void historyCoversAllOwnAccountsAndFiltersByType() throws Exception {
        var u = user("user3"); // customer 3 has a current and a savings account
        mvc.perform(get("/api/me/transactions?size=100").session(u)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(5)) // 4 current + 1 savings
                .andExpect(jsonPath("$.items[*].accountNumber", hasItems("20000003", "30000003")));
        mvc.perform(get("/api/me/transactions?type=DEBIT").session(u))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items[*].type", everyItem(is("DEBIT"))));
        mvc.perform(get("/api/me/transactions?type=BOGUS").session(u)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/me/transactions?from=2025-02-04&to=2025-02-28").session(u))
                .andExpect(jsonPath("$.totalElements").value(1)); // only the 05/02 direct debit
    }

    @Test void historyNeverLeaksOtherCustomersAndIsRoleProtected() throws Exception {
        var u = user("user1");
        mvc.perform(get("/api/me/transactions?size=100").session(u))
                .andExpect(jsonPath("$.items[*].accountNumber", everyItem(is("20000001"))));
        mvc.perform(get("/api/admin/transactions").session(u)).andExpect(status().isForbidden());
        mvc.perform(get("/api/me/transactions").session(admin())).andExpect(status().isForbidden());
        mvc.perform(get("/api/me/transactions")).andExpect(status().isUnauthorized());
    }

    @Test void transferShowsAsDebitAndCreditInBothCustomersHistory() throws Exception {
        var u1 = user("user1"); var u2 = user("user2");
        send(u1, "/api/me/transfers", "{\"fromAccount\":\"20000001\",\"toAccount\":\"20000002\",\"amount\":7.77}");
        mvc.perform(get("/api/me/transactions?size=1").session(u1))
                .andExpect(jsonPath("$.items[0].type").value("DEBIT")).andExpect(jsonPath("$.items[0].amount").value(7.77));
        mvc.perform(get("/api/me/transactions?size=1").session(u2))
                .andExpect(jsonPath("$.items[0].type").value("CREDIT")).andExpect(jsonPath("$.items[0].counterparty").value("20000001"));
        mvc.perform(get("/api/admin/transactions?size=2").session(admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].customerRef").exists());
    }

    // ---- chatbot ----

    @Test void chatbotAnswersBalanceHistoryAndTransferWithoutMovingMoney() throws Exception {
        var u = user("user4");
        mvc.perform(post("/api/me/chatbot").with(csrf()).session(u).contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"What is my balance?\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.reply", containsString("20000004")));
        mvc.perform(post("/api/me/chatbot").with(csrf()).session(u).contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"show my recent transactions\"}"))
                .andExpect(jsonPath("$.reply", containsString("Direct debit - Utilities")));
        mvc.perform(post("/api/me/chatbot").with(csrf()).session(u).contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"send 25 to 20000002\"}"))
                .andExpect(jsonPath("$.actions[0].target").value("/transfer?to=20000002&amount=25"));
        mvc.perform(post("/api/me/chatbot").with(csrf()).session(u).contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"I want to speak to a human\"}"))
                .andExpect(jsonPath("$.actions[0].kind").value("LIVE_AGENT"));
        mvc.perform(post("/api/me/chatbot").with(csrf()).session(u).contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"   \"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/me/chatbot").session(u).contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"hi\"}")).andExpect(status().isForbidden()); // CSRF
    }

    // ---- live support ----

    @Test void customerAndAdminCanChatLiveAndCustomersAreIsolated() throws Exception {
        var u = user("user5"); var other = user("user1"); var a = admin();
        mvc.perform(get("/api/me/support").session(u)).andExpect(jsonPath("$.conversationId").doesNotExist());

        send(u, "/api/me/support/messages", "{\"body\":\"My transfer is missing\"}");
        String thread = mvc.perform(get("/api/me/support").session(u)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN")).andExpect(jsonPath("$.messages", hasSize(2))) // system + customer
                .andReturn().getResponse().getContentAsString();
        long convId = json.readTree(thread).get("conversationId").asLong();

        // admin sees it waiting in the inbox, answers it
        mvc.perform(get("/api/admin/support/conversations?status=OPEN").session(a)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + convId + ")].waitingForAgent", contains(true)))
                .andExpect(jsonPath("$[?(@.id==" + convId + ")].customerRef", contains("CUST-00005")));
        send(a, "/api/admin/support/conversations/" + convId + "/messages", "{\"body\":\"Hi, let me look\"}");

        // customer polls with a cursor and gets only the new message
        JsonNode all = json.readTree(mvc.perform(get("/api/me/support").session(u)).andReturn().getResponse().getContentAsString());
        long lastSeen = all.get("messages").get(all.get("messages").size() - 2).get("id").asLong();
        mvc.perform(get("/api/me/support?after=" + lastSeen).session(u))
                .andExpect(jsonPath("$.messages", hasSize(1))).andExpect(jsonPath("$.messages[0].sender").value("ADMIN"))
                .andExpect(jsonPath("$.messages[0].body").value("Hi, let me look"));

        // another customer never sees this conversation
        mvc.perform(get("/api/me/support").session(other)).andExpect(jsonPath("$.conversationId").doesNotExist());

        // close; further staff replies are refused; customer's next message starts a fresh conversation
        mvc.perform(post("/api/admin/support/conversations/" + convId + "/close").with(csrf()).session(a)).andExpect(status().isNoContent());
        mvc.perform(post("/api/admin/support/conversations/" + convId + "/messages").with(csrf()).session(a)
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"x\"}"))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.error").value("CONVERSATION_CLOSED"));
        send(u, "/api/me/support/messages", "{\"body\":\"Another question\"}");
        mvc.perform(get("/api/me/support").session(u)).andExpect(jsonPath("$.conversationId", not(is((int) convId))))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test void supportEndpointsAreRoleProtectedAndValidated() throws Exception {
        var u = user("user2"); var a = admin();
        mvc.perform(get("/api/admin/support/conversations").session(u)).andExpect(status().isForbidden());
        mvc.perform(get("/api/me/support").session(a)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/support/conversations/999999").session(a)).andExpect(status().isNotFound());
        mvc.perform(post("/api/me/support/messages").with(csrf()).session(u).contentType(MediaType.APPLICATION_JSON)
                .content("{\"body\":\"" + "x".repeat(1001) + "\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/me/support/messages").with(csrf()).session(u).contentType(MediaType.APPLICATION_JSON)
                .content("{\"body\":\" \"}")).andExpect(status().isBadRequest());
    }
}
