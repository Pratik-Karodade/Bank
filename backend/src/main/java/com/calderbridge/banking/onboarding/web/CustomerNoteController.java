package com.calderbridge.banking.onboarding.web;

import com.calderbridge.banking.onboarding.service.CustomerNoteService;
import com.calderbridge.banking.onboarding.web.dto.*;
import com.calderbridge.banking.onboarding.web.mapper.CustomerNoteMapper;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers/{customerRef}/notes")
public class CustomerNoteController {
    private final CustomerNoteService service;
    private final CustomerNoteMapper mapper;

    public CustomerNoteController(CustomerNoteService service, CustomerNoteMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @GetMapping
    public List<NoteResponse> list(@PathVariable String customerRef) {
        return mapper.toResponses(service.list(customerRef));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteResponse create(@PathVariable String customerRef, @Valid @RequestBody NoteCreateRequest request) {
        return mapper.toResponse(service.create(customerRef, request));
    }
}
