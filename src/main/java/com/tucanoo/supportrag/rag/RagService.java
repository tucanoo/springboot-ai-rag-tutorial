package com.tucanoo.supportrag.rag;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.tucanoo.supportrag.web.dto.ChatAnswer;
import com.tucanoo.supportrag.web.dto.Source;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

/**
 * Answers a user question using RAG.
 *
 * <p>It calls the {@link ChatClient} (which already has the {@link QuestionAnswerAdvisor} attached).
 * The advisor retrieves the most relevant knowledge-base chunks and adds them to the prompt. After
 * the call we read those same chunks back from the response metadata, so the web page can show the
 * user which articles the answer was based on.
 */
@Service
public class RagService {

    private final ChatClient chatClient;

    public RagService(ChatClient supportChatClient) {
        this.chatClient = supportChatClient;
    }

    public ChatAnswer ask(String question) {
        ChatResponse response = chatClient.prompt()
                .user(question)
                .call()
                .chatResponse();

        String answer = (response != null && response.getResult() != null)
                ? response.getResult().getOutput().getText()
                : "Sorry, I could not generate an answer. Please try again.";

        List<Source> sources = extractSources(response);
        return new ChatAnswer(answer, sources);
    }

    /**
     * Reads the retrieved documents from the response metadata and turns them into a short, de-duplicated
     * list of sources (one entry per knowledge-base file).
     */
    private List<Source> extractSources(ChatResponse response) {
        if (response == null) {
            return List.of();
        }
        List<Document> documents = response.getMetadata().get(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS);
        if (documents == null || documents.isEmpty()) {
            return List.of();
        }

        // Several chunks can come from the same article. Keep only the first one per file.
        Map<String, Source> byFile = new LinkedHashMap<>();
        for (Document document : documents) {
            String file = String.valueOf(document.getMetadata().getOrDefault("source", "knowledge-base"));
            String title = String.valueOf(document.getMetadata().getOrDefault("title", prettifyFileName(file)));
            byFile.computeIfAbsent(file, key -> new Source(title, file, excerpt(document.getText())));
        }
        return new ArrayList<>(byFile.values());
    }

    /** Turns "04-password-reset.md" into "Password Reset". */
    private String prettifyFileName(String file) {
        String name = file.replaceFirst("^\\d+[-_]", "").replaceFirst("\\.md$", "").replace('-', ' ').replace('_', ' ');
        if (name.isBlank()) {
            return file;
        }
        String[] words = name.trim().split("\\s+");
        StringBuilder pretty = new StringBuilder();
        for (String word : words) {
            pretty.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(' ');
        }
        return pretty.toString().trim();
    }

    /** A short preview of the matching chunk for display under the answer. */
    private String excerpt(String text) {
        if (text == null) {
            return "";
        }
        String oneLine = text.replaceAll("\\s+", " ").trim();
        return oneLine.length() <= 160 ? oneLine : oneLine.substring(0, 160) + "…";
    }
}
