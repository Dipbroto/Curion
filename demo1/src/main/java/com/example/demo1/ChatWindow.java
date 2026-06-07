package com.example.demo1;

import com.example.demo1.model.ChatMessage;
import com.example.demo1.model.LocalDateTimeAdapter;
import com.example.demo1.network.Client;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDateTime;
import java.util.concurrent.*;
import java.util.*;

public class ChatWindow {
    @FXML private Label chatWithLabel;
    @FXML private VBox messagesBox;
    @FXML private TextField inputField;
    @FXML private ScrollPane scrollPane;

    private String partner;
    private ScheduledExecutorService executor;
    private final Gson gson = new GsonBuilder().registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter()).create();

    public void chatInitialization(String partnerUsername) {
        this.partner = partnerUsername;
        chatWithLabel.setText("Chat with " + partnerUsername);
        startMessaging();
    }

    @FXML
    public void initialize() {

    }

    @FXML
    private void sendMessage() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) return;

        if (partner == null || partner.isEmpty()) {
            showError("Recipient not specified");
            return;
        }

        System.out.println("Preparing message to: " + partner);

        ChatMessage msg = new ChatMessage(
                Session.loggedInUsername,
                partner,
                text,
                System.currentTimeMillis()
        );

        System.out.println("Constructed message: " + "To=" + msg.to + ", From=" + msg.from);

        new Thread(() -> {
            try {
                String json = gson.toJson(msg);
                System.out.println("Sending JSON: " + json);

                String resp = Client.request("SEND_MESSAGE", json);

                Platform.runLater(() -> {
                    if (resp == null) {
                        showError("No server response");
                    } else if (resp.startsWith("error")) {
                        showError(resp);
                    } else if ("success".equals(resp)) {
                        inputField.clear();
                        appendMessage(msg);
                    } else {
                        showError("Unexpected response: " + resp);
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> showError("Error: " + e.getMessage()));
                e.printStackTrace();
            }
        }).start();
    }

    private void startMessaging() {
        executor = Executors.newSingleThreadScheduledExecutor();
        executor.scheduleAtFixedRate(() -> {
            try {
                Map<String, String> request = new HashMap<>();
                request.put("currentUser", Session.loggedInUsername);
                request.put("otherUser", partner);

                String response = Client.request("GET_MESSAGES_WITH", gson.toJson(request));

                if (response != null && !response.startsWith("error")) {
                    List<ChatMessage> messages = gson.fromJson(response,
                            new TypeToken<List<ChatMessage>>(){}.getType());

                    Platform.runLater(() -> {
                        messagesBox.getChildren().clear();
                        messages.forEach(this::appendMessage);
                        scrollPane.setVvalue(1.0);
                    });
                }
            } catch (Exception e) {
                System.err.println("Polling error: " + e.getMessage());
            }
        }, 0, 1, TimeUnit.SECONDS);
    }

    private void appendMessage(ChatMessage m) {
        Label label = new Label(m.from + ": " + m.content);
        label.setStyle(m.from.equals(Session.loggedInUsername)
                ? "-fx-background-color:#cce5ff; -fx-padding:5;"
                : "-fx-background-color:#e2e3e5; -fx-padding:5;");
        messagesBox.getChildren().add(label);
    }

    private void showError(String message) {
        Alert a = new Alert(Alert.AlertType.ERROR, message);
        a.show();
    }
}