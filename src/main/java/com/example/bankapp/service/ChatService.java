package com.example.bankapp.service;

import com.example.bankapp.model.Account;
import com.example.bankapp.model.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    @Value("${ollama.url}")
    private String ollamaUrl;

    @Value("${ollama.model}")
    private String model;

    private final RestTemplate restTemplate;
    private final AccountService accountService;

    public ChatService(AccountService accountService) {
        this.accountService = accountService;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(180));
        this.restTemplate = new RestTemplate(factory);
    }

    public String chat(Account account, String userMessage) {
        List<Transaction> recent = accountService.getTransactionHistory(account);
        String context = buildContext(account, recent);

        Map<String, Object> request = Map.of(
            "model", model,
            "messages", List.of(
                Map.of("role", "system", "content", context),
                Map.of("role", "user", "content", userMessage)
            ),
            "stream", false,
            "options", Map.of(
                "num_predict", 128,
                "num_ctx", 1024
            )
        );

        try {
            Map<String, Object> response = restTemplate.postForObject(
                ollamaUrl + "/api/chat", request, Map.class
            );
            if (response != null && response.containsKey("message")) {
                Map<String, Object> message = (Map<String, Object>) response.get("message");
                Object content = message.get("content");
                return content != null ? content.toString() : "Sorry, I couldn't process that.";
            }
            return "Sorry, I couldn't process that.";
        } catch (Exception e) {
            log.error("Ollama chat call failed for model={} url={}", model, ollamaUrl, e);
            return "AI assistant is unavailable. Please make sure Ollama is running.";
        }
    }
    // buildContext(...) same rakho
}
