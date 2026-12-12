package com.studymate.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.studymate.dto.ChatRequest;
import com.studymate.dto.ChatResponse;
import com.studymate.dto.SourceReference;
import com.studymate.exception.BadRequestException;
import com.studymate.exception.DocumentNotFoundException;
import com.studymate.repository.DocumentRepository;

/**
 * Answers a question from the PDFs: find context with vector search, then ask Gemini.
 */
@Service
public class ChatService {

    static final String NOT_FOUND_ANSWER =
            "I could not find this information in the uploaded documents.";

    private static final String SYSTEM_PROMPT = """
            You are StudyMate, a study assistant that answers questions about the user's uploaded PDF documents.

            Rules:
            1. Use ONLY the provided document context. Do not use outside knowledge.
            2. If the context does not contain the answer, reply exactly:
               "I could not find this information in the uploaded documents."
            3. Never invent facts, page numbers or file names.
            4. Answer in short, clear sentences. Use the document's own terms.
            5. When you use a source, mention its file name and page number in this form: (file.pdf, page 3).
            """;

    private final RagService ragService;
    private final DocumentRepository documentRepository;
    private final org.springframework.ai.chat.client.ChatClient chatClient;

    public ChatService(RagService ragService,
                       DocumentRepository documentRepository,
                       org.springframework.ai.chat.client.ChatClient chatClient) {
        this.ragService = ragService;
        this.documentRepository = documentRepository;
        this.chatClient = chatClient;
    }

    public ChatResponse ask(ChatRequest request) {
        if (request == null) {
            throw new BadRequestException("The request body is missing.");
        }
        String question = request.question() == null ? "" : request.question().trim();
        if (question.isEmpty()) {
            throw new BadRequestException("Please type a question.");
        }
        if (question.length() > 2000) {
            throw new BadRequestException("The question is too long. Use 2000 characters or fewer.");
        }

        String documentId = request.documentId() == null || request.documentId().isBlank()
                ? null
                : request.documentId().trim();

        if (documentId != null && !documentRepository.existsById(documentId)) {
            throw new DocumentNotFoundException("Document not found: " + documentId);
        }

        List<SourceReference> sources = ragService.retrieve(question, documentId);
        if (sources.isEmpty()) {
            return new ChatResponse(NOT_FOUND_ANSWER, List.of());
        }
        return new ChatResponse(generateAnswer(question, sources), sources);
    }

    private String generateAnswer(String question, List<SourceReference> sources) {
        StringBuilder context = new StringBuilder();
        int number = 1;
        for (SourceReference source : sources) {
            context.append("[Source ").append(number++).append("] ")
                    .append(source.filename()).append(", page ").append(source.pageNumber())
                    .append('\n')
                    .append(source.text())
                    .append("\n\n");
        }

        String userPrompt = "Document context:\n\n" + context
                + "\nQuestion: " + question + "\n\n"
                + "Answer using only the document context above.";

        try {
            String answer = chatClient.prompt()
                    .system(SYSTEM_PROMPT)
                    .user(userPrompt)
                    .call()
                    .content();
            if (answer == null || answer.isBlank()) {
                return NOT_FOUND_ANSWER;
            }
            return answer.trim();
        } catch (Exception ex) {
            throw new com.studymate.exception.AiServiceException(
                    "The AI model did not answer. Check the GEMINI_API_KEY value and the internet connection.",
                    ex);
        }
    }
}
