package com.vega.erp.service;

import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

@Service
public class AiService {

    private final WebClient webClient;
    private final DashboardService dashboardService;

    public AiService(WebClient.Builder webClientBuilder, DashboardService dashboardService) {
        this.webClient = webClientBuilder.baseUrl("http://localhost:11434").build();
        this.dashboardService = dashboardService;
    }

    public Mono<String> askAssistant(String question) {
        // Here we build a prompt that gives the AI some context about the ERP state.
        String context = String.format("Current ERP State: Total Sales: ₹%s, Total Invoices: %d. ",
                dashboardService.getTodaySales(), dashboardService.getTotalInvoices());
                
        String prompt = context + "User asks: " + question;

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", "llama3");
        requestBody.put("prompt", prompt);
        requestBody.put("stream", false);

        return webClient.post()
                .uri("/api/generate")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> (String) response.get("response"))
                .onErrorReturn("I'm sorry, I cannot reach the local AI engine at the moment. Please make sure Ollama is running.");
    }
}
