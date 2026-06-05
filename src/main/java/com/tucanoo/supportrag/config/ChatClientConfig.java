package com.tucanoo.supportrag.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Builds the {@link ChatClient} used by the support assistant.
 *
 * <p>The important part is the {@link QuestionAnswerAdvisor}. Before every call it searches the
 * vector store for the chunks most similar to the user's question, and adds them to the prompt as
 * context. This is the "Retrieval" and "Augmented" part of RAG. The language model then generates
 * an answer using that context.
 */
@Configuration
public class ChatClientConfig {

    /**
     * The system prompt tells the model how to behave. We keep it strict: answer only from the
     * provided context, and admit when the answer is not there. This is what stops the assistant
     * from making things up (hallucinating).
     */
    private static final String SYSTEM_PROMPT = """
            You are a friendly customer support assistant for "Tucanoo Cloud", a cloud platform
            for hosting and managing web applications.

            Answer the user's question using ONLY the context that is given to you from the
            knowledge base. Follow these rules:
            - If the answer is not in the context, say clearly that you do not have that
              information, and suggest the user contact support. Never guess or invent details.
            - Keep answers short, clear and friendly. Use simple words.
            - When it helps, give the steps as a short numbered list.
            """;

    @Bean
    public ChatClient supportChatClient(ChatClient.Builder builder,
                                        VectorStore vectorStore,
                                        @Value("${app.rag.top-k}") int topK,
                                        @Value("${app.rag.similarity-threshold}") double similarityThreshold) {

        // How the advisor searches the vector store for relevant chunks.
        SearchRequest searchRequest = SearchRequest.builder()
                .topK(topK)                                  // how many chunks to retrieve
                .similarityThreshold(similarityThreshold)    // ignore weak matches below this score
                .build();

        QuestionAnswerAdvisor ragAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(searchRequest)
                .build();

        return builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(ragAdvisor)
                .build();
    }
}
