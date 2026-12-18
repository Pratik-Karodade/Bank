package com.calderbridge.banking.onboarding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.calderbridge.banking.onboarding.repository.CustomerRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/** Full-stack tests against the real H2 schema + Flyway seed. */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // these endpoints are admin-only; auth rules are tested in AuthAndBankingTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired CustomerRepository customers;

    @Test void seedHas18BranchesSortedWithExactTotals() throws Exception { // AC-01, AC-15
        var res = mvc.perform(get("/api/branches")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(18))).andReturn();
        String json = res.getResponse().getContentAsString();
        var tree = new com.fasterxml.jackson.databind.ObjectMapper().readTree(json);
        String prev = "";
        for (var b : tree) {
            assertThat(b.get("name").asText().compareTo(prev)).isGreaterThanOrEqualTo(0);
            prev = b.get("name").asText();
            BigDecimal sql = jdbc.queryForObject("""
                select coalesce(sum(c.opening_deposit),0) from customer c join branch b on b.id=c.branch_id
                where b.branch_ref=?""", BigDecimal.class, b.get("branchRef").asText());
            assertThat(b.get("totalOnDeposit").decimalValue()).isEqualByComparingTo(sql);
        }
    }

    @Test void unknownBranch404() throws Exception { // AC-03
        mvc.perform(get("/api/branches/BR-9999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("BRANCH_NOT_FOUND"));
    }

    @Test void defaultPage() throws Exception { // AC-04
        mvc.perform(get("/api/customers")).andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0)).andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(150)).andExpect(jsonPath("$.totalPages").value(8))
                .andExpect(jsonPath("$.items", hasSize(20)));
    }

    @Test void statusFilter() throws Exception { // AC-05
        mvc.perform(get("/api/customers?status=CLOSED")).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].status", everyItem(is("CLOSED"))));
        mvc.perform(get("/api/customers?status=FROZEN")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
        mvc.perform(get("/api/customers?size=0")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
    }

    @Test void searchIsCaseInsensitive() throws Exception { // AC-06
        mvc.perform(get("/api/customers/search?q=PATEL")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].lastName").exists());
        mvc.perform(get("/api/customers/search")).andExpect(status().isBadRequest());
    }

    @Test void detailHasNoRestrictedFields() throws Exception { // AC-07, AC-08
        String body = mvc.perform(get("/api/customers/CUST-00009")).andExpect(status().isOk())
                .andExpect(jsonPath("$.branch.branchRef").exists()).andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("sanctions", "nationalInsurance", "dateOfBirth", "Synthetic restricted");
        mvc.perform(get("/api/customers/CUST-99999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("CUSTOMER_NOT_FOUND"));
    }

    @Test void updateKeepsStatusWhenOmittedAndRejectsBadInput() throws Exception { // AC-09, AC-10
        String before = jdbc.queryForObject("select status from customer where customer_ref='CUST-00002'", String.class);
        mvc.perform(put("/api/customers/CUST-00002").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstName\":\"Asha\",\"lastName\":\"Patel\",\"email\":\"asha@example.test\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.firstName").value("Asha"))
                .andExpect(jsonPath("$.status").value(before));
        mvc.perform(put("/api/customers/CUST-00002").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstName\":\"\",\"lastName\":\"X\",\"email\":\"bad\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.firstName").exists())
                .andExpect(jsonPath("$.fields.email").exists());
        mvc.perform(put("/api/customers/CUST-00002").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstName\":\"A\",\"lastName\":\"B\",\"email\":\"a@b.co\",\"status\":\"FROZEN\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.status").exists());
        assertThat(jdbc.queryForObject("select first_name from customer where customer_ref='CUST-00002'", String.class))
                .isEqualTo("Asha");
    }

    @Test void notesNewestFirstAndBackdatedNoteKeepsLastContact() throws Exception { // AC-11, AC-12
        mvc.perform(post("/api/customers/CUST-00003/notes").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"PHONE_CALL\",\"subject\":\"Newer\",\"occurredAt\":\"2026-01-15T10:00:00Z\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/customers/CUST-00003/notes").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"EMAIL\",\"subject\":\"Older\",\"occurredAt\":\"2025-01-15T10:00:00Z\"}"))
                .andExpect(status().isCreated());
        assertThat(customers.findByCustomerRef("CUST-00003").orElseThrow().getLastContactedAt().toString())
                .isEqualTo("2026-01-15T10:00:00Z");
        mvc.perform(get("/api/customers/CUST-00003/notes")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subject").value("Newer"));
        mvc.perform(post("/api/customers/CUST-00003/notes").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"NOPE\",\"subject\":\"x\"}")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/customers/CUST-99999/notes")).andExpect(status().isNotFound());
    }

    @Test void importReportsEveryRow() throws Exception { // AC-13, AC-14
        String csv = """
            branch_ref,first_name,last_name,national_insurance_number,email,phone,opening_deposit
            BR-0001,Ada,Lovelace,AB123456C,ADA@Example.test,,100.50
            BR-0001,Dup,Licate,AB 12 34 56 C,dup@example.test,,10
            BR-9999,No,Branch,CD123456A,nb@example.test,,10
            BR-0001,"Quote, Comma",Name,EF123456B,q@example.test,,abc
            BR-0001,Bad,Ni,12345,bn@example.test,,10
            """;
        mvc.perform(post("/api/customers/import").with(csrf()).contentType("text/csv").content(csv))
                .andExpect(status().isOk())
                .andExpect(content().string(startsWith("Import complete.")))
                .andExpect(content().string(containsString("created=1")))
                .andExpect(content().string(containsString("skipped=1")))
                .andExpect(content().string(containsString("rejected=3")));
        assertThat(jdbc.queryForObject("select count(*) from customer where national_insurance_number='AB123456C'", Integer.class)).isEqualTo(1);
        mvc.perform(post("/api/customers/import").with(csrf()).contentType("text/csv").content("a,b\n1,2\n"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("IMPORT_FORMAT_INVALID"));
        mvc.perform(post("/api/customers/import").with(csrf()).contentType("text/csv").content(" "))
                .andExpect(status().isBadRequest());
    }
}
