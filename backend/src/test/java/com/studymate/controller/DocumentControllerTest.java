package com.studymate.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.studymate.dto.DocumentResponse;
import com.studymate.service.DocumentService;

@WebMvcTest(DocumentController.class)
class DocumentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DocumentService documentService;

    @Test
    void uploadReturnsCreatedDocument() throws Exception {
        DocumentResponse response = new DocumentResponse("d1", "notes.pdf", 1024, 2, 4, "READY", null,
                Instant.parse("2026-01-01T10:00:00Z"));
        when(documentService.upload(any())).thenReturn(response);

        MockMultipartFile file = new MockMultipartFile("file", "notes.pdf", "application/pdf",
                "%PDF-1.4 test".getBytes());

        mockMvc.perform(multipart("/api/documents/upload").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("d1"))
                .andExpect(jsonPath("$.filename").value("notes.pdf"))
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.chunkCount").value(4));
    }

    @Test
    void listsDocuments() throws Exception {
        when(documentService.findAll()).thenReturn(List.of(
                new DocumentResponse("d1", "notes.pdf", 10, 1, 1, "READY", null, Instant.now())));

        mockMvc.perform(get("/api/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].filename").value("notes.pdf"));
    }

    @Test
    void deletesDocument() throws Exception {
        doNothing().when(documentService).delete("d1");

        mockMvc.perform(delete("/api/documents/d1"))
                .andExpect(status().isNoContent());
    }
}
