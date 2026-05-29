package com.vega.erp.controller;

import com.vega.erp.service.AiService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import org.springframework.stereotype.Component;

@Component
public class AiChatController {

    @FXML private TextArea chatHistoryArea;
    @FXML private TextField messageField;

    private final AiService aiService;

    public AiChatController(AiService aiService) {
        this.aiService = aiService;
    }

    @FXML
    public void handleSendMessage() {
        String message = messageField.getText();
        if (message.isBlank()) return;

        chatHistoryArea.appendText("You: " + message + "\n");
        messageField.clear();
        messageField.setDisable(true);

        aiService.askAssistant(message).subscribe(response -> {
            Platform.runLater(() -> {
                chatHistoryArea.appendText("VEGA AI: " + response + "\n\n");
                messageField.setDisable(false);
                messageField.requestFocus();
            });
        });
    }
}
