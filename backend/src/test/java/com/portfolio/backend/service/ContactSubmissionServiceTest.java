package com.portfolio.backend.service;

import com.portfolio.backend.dto.ContactSubmissionRequest;
import com.portfolio.backend.dto.ContactSubmissionResponse;
import com.portfolio.backend.model.ContactSubmission;
import com.portfolio.backend.repository.ContactSubmissionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContactSubmissionServiceTest {

    @Mock
    private ContactSubmissionRepository repository;

    @InjectMocks
    private ContactSubmissionService service;

    @Test
    void submitSavesAndReturnsResponse() {
        ContactSubmissionRequest request = new ContactSubmissionRequest();
        request.setName("Alice");
        request.setEmail("alice@example.com");
        request.setSubject("Hello");
        request.setMessage("Hi there");

        ContactSubmission saved = new ContactSubmission("Alice", "alice@example.com", "Hello", "Hi there");
        saved.setId("abc123");
        when(repository.save(org.mockito.ArgumentMatchers.any(ContactSubmission.class))).thenReturn(saved);

        ContactSubmissionResponse response = service.submit(request);

        verify(repository).save(org.mockito.ArgumentMatchers.any(ContactSubmission.class));
        assertThat(response.getId()).isEqualTo("abc123");
        assertThat(response.getName()).isEqualTo("Alice");
        assertThat(response.getEmail()).isEqualTo("alice@example.com");
        assertThat(response.getSubject()).isEqualTo("Hello");
        assertThat(response.getMessage()).isEqualTo("Hi there");
        assertThat(response.getCreatedAt()).isNotNull();
    }
}
