package com.studymate.config;

import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    /**
     * SimpleVectorStore keeps vectors in memory and can save them to a file, so
     * the documents survive a backend restart.
     */
    @Bean
    public SimpleVectorStore vectorStore(EmbeddingModel embeddingModel, AppProperties properties) {
        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();
        Path file = properties.vectorStorePath();
        if (Files.exists(file)) {
            try {
                store.load(file.toFile());
                log.info("Loaded vector store from {}", file);
            } catch (Exception ex) {
                log.warn("Could not load vector store from {}: {}", file, ex.getMessage());
            }
        }
        return store;
    }

    @Bean
    public ChatClient chatClient(ChatModel chatModel) {
        return ChatClient.builder(chatModel).build();
    }
}
