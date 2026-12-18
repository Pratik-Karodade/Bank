package com.calderbridge.banking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"bank.security.admin-password=Admin-pw-for-tests-1", "bank.security.demo-user-password=User-pw-for-tests-1", "bank.security.simple-demo-logins=false"})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AuthAndBankingTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private MockHttpSession login(String user, String pw, String role) throws Exception {
        var res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\",\"role\":\"%s\"}".formatted(user, pw, role)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value(role)).andReturn();
        return (MockHttpSession) res.getRequest().getSession(false);
    }
    private MockHttpSession user() throws Exception { return login("user1", "User-pw-for-tests-1", "USER"); }
    private MockHttpSession admin() throws Exception { return login("admin", "Admin-pw-for-tests-1", "ADMIN"); }

    @Test void anonymousIs401() throws Exception {
        mvc.perform(get("/api/me/accounts")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/accounts")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/customers")).andExpect(status().isUnauthorized());
    }

    @Test void wrongPasswordAndWrongPortalAreIndistinguishable() throws Exception {
        String bad = "{\"username\":\"user1\",\"password\":\"nope\",\"role\":\"USER\"}";
        String wrongPortal = "{\"username\":\"user1\",\"password\":\"User-pw-for-tests-1\",\"role\":\"ADMIN\"}";
        var a = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(bad))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        var b = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrongPortal))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        assertThat(a).isEqualTo(b);
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"Admin-pw-for-tests-1\",\"role\":\"USER\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test void userCannotReachAdminAndAdminCannotReachUserEndpoints() throws Exception {
        var u = user();
        mvc.perform(get("/api/admin/accounts").session(u)).andExpect(status().isForbidden());
        mvc.perform(get("/api/customers").session(u)).andExpect(status().isForbidden());
        var a = admin();
        mvc.perform(get("/api/me/accounts").session(a)).andExpect(status().isForbidden());
    }

    @Test void userSeesOnlyOwnAccountsAndStatement() throws Exception {
        var u = user();
        mvc.perform(get("/api/me/accounts").session(u)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accountNumber").value("20000001"));
        mvc.perform(get("/api/me/accounts/20000001/transactions").session(u)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(4))); // 4 seeded (+1 if the transfer test ran first)
        mvc.perform(get("/api/me/accounts/20000001/transactions?to=2025-02-28&size=1").session(u))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.items[0].description").value("Direct debit - Utilities"));
        mvc.perform(get("/api/me/accounts/20000002/transactions").session(u)).andExpect(status().isNotFound());
    }

    @Test void transferMovesMoneyAtomicallyAndWritesBothStatements() throws Exception {
        var u = user();
        BigDecimal before = bal("20000001"), toBefore = bal("20000002");
        mvc.perform(post("/api/me/transfers").with(csrf()).session(u).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fromAccount\":\"20000001\",\"toAccount\":\"20000002\",\"amount\":10.25,\"reference\":\"rent\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.transferRef").exists());
        assertThat(bal("20000001")).isEqualByComparingTo(before.subtract(new BigDecimal("10.25")));
        assertThat(bal("20000002")).isEqualByComparingTo(toBefore.add(new BigDecimal("10.25")));
        mvc.perform(get("/api/me/accounts/20000001/transactions").session(u))
                .andExpect(jsonPath("$.items[0].type").value("DEBIT")).andExpect(jsonPath("$.items[0].amount").value(10.25));
    }

    @Test void transferRejectsBadInput() throws Exception {
        var u = user();
        String tpl = "{\"fromAccount\":\"%s\",\"toAccount\":\"%s\",\"amount\":%s}";
        // someone else's source account
        expectTransfer(u, tpl.formatted("20000002", "20000001", "1.00"), 404, "ACCOUNT_NOT_FOUND");
        // more than the balance
        expectTransfer(u, tpl.formatted("20000001", "20000002", "999999999.00"), 422, "INSUFFICIENT_FUNDS");
        expectTransfer(u, tpl.formatted("20000001", "20000001", "1.00"), 422, "SAME_ACCOUNT");
        expectTransfer(u, tpl.formatted("20000001", "29999999", "1.00"), 422, "DESTINATION_NOT_FOUND");
        expectTransfer(u, tpl.formatted("20000001", "20000002", "-5"), 400, "VALIDATION_FAILED");
        expectTransfer(u, tpl.formatted("20000001", "20000002", "1.005"), 400, "VALIDATION_FAILED");
    }

    @Test void transferWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/api/me/transfers").session(user()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fromAccount\":\"20000001\",\"toAccount\":\"20000002\",\"amount\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test void adminSeesAllAccountsCardsAndLoans() throws Exception {
        var a = admin();
        mvc.perform(get("/api/admin/accounts?size=100").session(a)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(200)); // 150 current + 50 savings
        mvc.perform(get("/api/admin/cards").session(a)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(75))
                .andExpect(jsonPath("$.items[0].maskedNumber", startsWith("**** **** **** ")));
        mvc.perform(get("/api/admin/loans").session(a)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(30));
    }

    @Test void logoutEndsSession() throws Exception {
        var u = user();
        mvc.perform(post("/api/auth/logout").with(csrf()).session(u)).andExpect(status().isNoContent());
        mvc.perform(get("/api/me/accounts").session(u)).andExpect(status().isUnauthorized());
    }

    @Test void seededBalancesEqualStatementHistory() {
        Integer mismatches = jdbc.queryForObject("""
            select count(*) from account a where a.balance <>
              (select coalesce(sum(case when t.type='CREDIT' then t.amount else -t.amount end),0)
               from bank_transaction t where t.account_id=a.id)""", Integer.class);
        assertThat(mismatches).isZero();
    }

    private void expectTransfer(MockHttpSession s, String body, int status, String code) throws Exception {
        mvc.perform(post("/api/me/transfers").with(csrf()).session(s).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(status)).andExpect(jsonPath("$.error").value(code));
    }
    private BigDecimal bal(String n) {
        return jdbc.queryForObject("select balance from account where account_number=?", BigDecimal.class, n);
    }
}
