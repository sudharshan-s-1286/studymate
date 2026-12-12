package com.studymate.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.studymate.dto.ChatResponse;
import com.studymate.dto.SourceReference;
import com.studymate.exception.DocumentNotFoundException;
import com.studymate.service.ChatService;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChatService chatService;

    @Test
    void returnsAnswerWithSources() throws Exception {
        SourceReference source = new SourceReference("d1", "notes.pdf", 3, "Some text", 0.81, "Some text");
        when(chatService.ask(any())).thenReturn(new ChatResponse("The answer.", List.of(source)));

        mockMvc.perform(post("/api/chat/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is ATP?\",\"documentId\":\"d1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("The answer."))
                .andExpect(jsonPath("$.sources[0].filename").value("notes.pdf"))
                .andExpect(jsonPath("$.sources[0].pageNumber").value(3));
    }

    @Test
    void returns404ForUnknownDocument() throws Exception {
        when(chatService.ask(any())).thenThrow(new DocumentNotFoundException("Document not found: x"));

        mockMvc.perform(post("/api/chat/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"hi\",\"documentId\":\"x\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Document not found: x"));
    }
}
