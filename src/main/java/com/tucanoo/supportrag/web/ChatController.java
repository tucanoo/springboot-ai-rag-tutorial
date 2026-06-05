package com.tucanoo.supportrag.web;

import com.tucanoo.supportrag.rag.RagService;
import com.tucanoo.supportrag.web.dto.ChatAnswer;
import com.tucanoo.supportrag.web.dto.ChatRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Serves the chat page and the JSON endpoint the page calls.
 */
@Controller
public class ChatController {

    private final RagService ragService;

    public ChatController(RagService ragService) {
        this.ragService = ragService;
    }

    /** The chat web page (Thymeleaf template at templates/chat.html). */
    @GetMapping("/")
    public String index() {
        return "chat";
    }

    /** The browser posts the question here and gets back the answer + sources as JSON. */
    @PostMapping("/api/chat")
    @ResponseBody
    public ChatAnswer chat(@RequestBody ChatRequest request) {
        return ragService.ask(request.question());
    }
}
