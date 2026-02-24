package com.nextgenERP.ai_support.service;



import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class AiViewDraftService {

    private final ChatClient chatClient;

    public AiViewDraftService(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    public String generateDraft(String prompt) {

        return chatClient.prompt()
                .user(prompt)
                .call()
                .content();
    }
}

