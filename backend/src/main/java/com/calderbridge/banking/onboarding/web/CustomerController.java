package com.calderbridge.banking.onboarding.web;

import com.calderbridge.banking.onboarding.domain.CustomerStatus;
import com.calderbridge.banking.onboarding.service.CustomerImportService;
import com.calderbridge.banking.onboarding.service.CustomerService;
import com.calderbridge.banking.onboarding.web.dto.*;
import com.calderbridge.banking.onboarding.web.mapper.CustomerMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/api/customers")
public class CustomerController {
    private final CustomerService customers;
    private final CustomerImportService importer;
    private final CustomerMapper mapper;

    public CustomerController(CustomerService customers, CustomerImportService importer, CustomerMapper mapper) {
        this.customers = customers;
        this.importer = importer;
        this.mapper = mapper;
    }

    @GetMapping
    public PageResponse<CustomerSummaryResponse> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) CustomerStatus status) {
        return PageResponse.of(customers.list(page, size, status).map(mapper::toSummary));
    }

    @GetMapping("/search")
    public List<CustomerSummaryResponse> search(@RequestParam @NotBlank @Size(max = 100) String q) {
        return mapper.toSummaries(customers.search(q));
    }

    @GetMapping("/{customerRef}")
    public CustomerDetailResponse get(@PathVariable String customerRef) {
        return mapper.toDetail(customers.get(customerRef));
    }

    @PutMapping("/{customerRef}")
    public CustomerSummaryResponse update(@PathVariable String customerRef,
                                          @Valid @RequestBody CustomerUpdateRequest request) {
        return mapper.toSummary(customers.update(customerRef, request));
    }

    @PostMapping(value = "/import", consumes = "text/csv", produces = MediaType.TEXT_PLAIN_VALUE)
    public String importCsv(@RequestBody String csv) { return importer.importCsv(csv); }
}
