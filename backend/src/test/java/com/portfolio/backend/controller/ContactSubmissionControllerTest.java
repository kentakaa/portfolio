package com.portfolio.backend.controller;

import com.portfolio.backend.dto.ContactSubmissionRequest;
import com.portfolio.backend.dto.ContactSubmissionResponse;
import com.portfolio.backend.service.ContactSubmissionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ContactSubmissionControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ContactSubmissionService service;

    @InjectMocks
    private ContactSubmissionController controller;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void submitReturnsCreated() throws Exception {
        ContactSubmissionRequest request = new ContactSubmissionRequest();
        request.setName("Alice");
        request.setEmail("alice@example.com");
        request.setSubject("Hello");
        request.setMessage("Hi there");

        ContactSubmissionResponse response = new ContactSubmissionResponse();
        response.setId("abc123");
        response.setName("Alice");
        response.setEmail("alice@example.com");
        response.setSubject("Hello");
        response.setMessage("Hi there");

        when(service.submit(any(ContactSubmissionRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("abc123"))
                .andExpect(jsonPath("$.name").value("Alice"))
                .andExpect(jsonPath("$.email").value("alice@example.com"));
    }

    @Test
    void submitWithInvalidRequestReturnsBadRequest() throws Exception {
        ContactSubmissionRequest request = new ContactSubmissionRequest();

        mockMvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
