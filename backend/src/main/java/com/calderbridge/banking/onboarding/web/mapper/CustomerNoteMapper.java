package com.calderbridge.banking.onboarding.web.mapper;

import com.calderbridge.banking.onboarding.domain.CustomerNote;
import com.calderbridge.banking.onboarding.web.dto.NoteResponse;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class CustomerNoteMapper {
    public NoteResponse toResponse(CustomerNote n) {
        return new NoteResponse(n.getId(), n.getType(), n.getSubject(), n.getDetail(), n.getOccurredAt());
    }

    public List<NoteResponse> toResponses(List<CustomerNote> ns) {
        return ns.stream().map(this::toResponse).toList();
    }
}
