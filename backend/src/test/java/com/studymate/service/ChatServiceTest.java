package com.studymate.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.ai.chat.client.ChatClient;

import com.studymate.dto.ChatRequest;
import com.studymate.dto.ChatResponse;
import com.studymate.dto.SourceReference;
import com.studymate.exception.BadRequestException;
import com.studymate.exception.DocumentNotFoundException;
import com.studymate.repository.DocumentRepository;

class ChatServiceTest {

    private RagService ragService;
    private DocumentRepository documentRepository;
    private ChatClient chatClient;
    private ChatService chatService;

    @BeforeEach
    void setUp() {
        ragService = mock(RagService.class);
        documentRepository = mock(DocumentRepository.class);
        chatClient = mock(ChatClient.class, withSettings().defaultAnswer(Answers.RETURNS_DEEP_STUBS));
        chatService = new ChatService(ragService, documentRepository, chatClient);
    }

    @Test
    void rejectsBlankQuestion() {
        assertThatThrownBy(() -> chatService.ask(new ChatRequest("  ", null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void returnsFallbackWhenNoChunksMatch() {
        when(ragService.retrieve("unknown", null)).thenReturn(List.of());

        ChatResponse response = chatService.ask(new ChatRequest("unknown", null));

        assertThat(response.answer()).isEqualTo(ChatService.NOT_FOUND_ANSWER);
        assertThat(response.sources()).isEmpty();
        verify(chatClient, never()).prompt();
    }

    @Test
    void answersWithRetrievedContextAndSources() {
        SourceReference source =
                new SourceReference("d1", "notes.pdf", 2, "ATP is produced by mitochondria.", 0.82, "ATP is produced by mitochondria.");
        when(ragService.retrieve("What produces ATP?", "d1")).thenReturn(List.of(source));
        when(documentRepository.existsById("d1")).thenReturn(true);
        when(chatClient.prompt().system(anyString()).user(anyString()).call().content())
                .thenReturn("Mitochondria produce ATP (notes.pdf, page 2).");

        ChatResponse response = chatService.ask(new ChatRequest("What produces ATP?", "d1"));

        assertThat(response.answer()).contains("Mitochondria");
        assertThat(response.sources()).containsExactly(source);
        verify(chatClient, atLeastOnce()).prompt();
    }

    @Test
    void rejectsUnknownDocumentId() {
        when(documentRepository.existsById("missing")).thenReturn(false);

        assertThatThrownBy(() -> chatService.ask(new ChatRequest("hello", "missing")))
                .isInstanceOf(DocumentNotFoundException.class);
        verify(ragService, never()).retrieve(any(), any());
    }
}
