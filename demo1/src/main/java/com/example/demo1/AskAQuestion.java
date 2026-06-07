package com.example.demo1;

import com.example.demo1.model.User;
import com.example.demo1.network.Client;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import com.example.demo1.model.Question;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import com.example.demo1.model.LocalDateTimeAdapter;
import javafx.scene.layout.GridPane;

import java.time.LocalDateTime;

public class AskAQuestion {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter()).create();

    @FXML
    private TextArea questionField;
    @FXML
    private Label statusLabel;

    @FXML
    private TextField usernameSearchField;
    @FXML
    private Label searchStatusLabel;
    @FXML
    private Label friendStatusLabel;

    private static final AtomicInteger idGenerator = new AtomicInteger((int) System.currentTimeMillis());

    private final Gson gson = new GsonBuilder().setPrettyPrinting().registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter()).create();

    @FXML
    private void postQuestionFunc() {
        String questionText = questionField.getText().trim();
        if (questionText.isEmpty()) {
            statusLabel.setText("Please type your question...");
            return;
        }

        String username = Session.loggedInUsername;
        if (username == null || username.isEmpty()) {
            statusLabel.setText("Error: You must be logged in to post a question.");
            return;
        }

        Question question = new Question(idGenerator.getAndIncrement(), username, questionText);
        String json = gson.toJson(question);

        statusLabel.setText("Posting question...");
        new Thread(() -> {
            String response = Client.request("POST_QUESTION", json);
            javafx.application.Platform.runLater(() -> {
                if (response != null && !response.startsWith("error")) {
                    statusLabel.setText("Question posted successfully!");
                    questionField.clear();
                    try {
                        new Main().changeScene("fxml_files/afterLogin.fxml");
                    } catch (IOException e) {
                        e.printStackTrace();
                        statusLabel.setText("Error returning home after posting.");
                    }
                } else {
                    statusLabel.setText("Error: Failed to post question to server. " + (response != null ? response : "No response."));
                }
            });
        }).start();
    }

    @FXML
    private void goHome() throws IOException {
        new Main().changeScene("fxml_files/afterLogin.fxml");
    }

    @FXML
    private void findUser() {
        String name = usernameSearchField.getText().trim();
        if (name.isEmpty()) {
            searchStatusLabel.setText("Please enter a username...");
            return;
        }

        searchStatusLabel.setText("Searching...");

        new Thread(() -> {
            JsonObject request = new JsonObject();
            request.addProperty("username", name);

            String response = Client.request("FIND_USER", request.toString());

            Platform.runLater(() -> {
                if (response == null) {
                    searchStatusLabel.setText("Searching failed.");
                    return;
                }

                if (response.startsWith("error")) {
                    searchStatusLabel.setText(response.substring(6));
                    return;
                }

                try {
                    Gson gson = new GsonBuilder().registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter()).create();
                    User user = gson.fromJson(response, User.class);
                    showUserProfileDialog(user);
                    searchStatusLabel.setText("");
                } catch (Exception e) {
                    searchStatusLabel.setText("Invalid user data");
                    e.printStackTrace();
                }
            });
        }).start();
    }

    private void showUserProfileDialog(User targetUser) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("User Profile");
        dialog.setHeaderText("User Details");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        grid.add(new Label("Username:"), 0, 0);
        grid.add(new Label(targetUser.username), 1, 0);
        grid.add(new Label("Email:"), 0, 1);
        grid.add(new Label(targetUser.email), 1, 1);


        dialog.getDialogPane().setContent(grid);

        ButtonType sendRequestButton = new ButtonType("Send Friend Request", ButtonBar.ButtonData.OK_DONE);
        ButtonType closeButton = new ButtonType("Close", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(sendRequestButton, closeButton);

        Optional<ButtonType> result = dialog.showAndWait();
        result.ifPresent(buttonType -> {
            if (buttonType == sendRequestButton) {
                sendFriendRequest(targetUser.username);
            }
        });
    }

    private void sendFriendRequest(String toUser) {

        if (toUser == null || toUser.isEmpty()) {
            updateFriendStatus("Error: Invalid target user", false);
            return;
        }

        String fromUser = Session.loggedInUsername;
        if (fromUser == null || fromUser.isEmpty()) {
            updateFriendStatus("Error: Not logged in", false);
            return;
        }

        if (fromUser.equals(toUser)) {
            updateFriendStatus("Cannot send request to yourself", false);
            return;
        }

        FriendRequest req = new FriendRequest(fromUser, toUser, LocalDateTime.now());
        JsonObject requestJson = new JsonObject();
        requestJson.addProperty("from", req.from);
        requestJson.addProperty("to", req.to);
        requestJson.add("timestamp", GSON.toJsonTree(req.timestamp));

        updateFriendStatus("Sending request to " + toUser + "...", true);

        new Thread(() -> {
            String response = Client.request("SEND_FRIEND_REQUEST", requestJson.toString());

            Platform.runLater(() -> {
                if (response == null) {
                    updateFriendStatus("Server unavailable", false);
                    return;
                }

                if (response.startsWith("error")) {
                    updateFriendStatus("Error: " + response.substring(6), false);
                    return;
                }

                if (response.equals("success")) {
                    updateFriendStatus("Request sent to " + toUser, true);
                } else {
                    updateFriendStatus("Unexpected response", false);
                }
            });
        }).start();
    }

    private void updateFriendStatus(String message, boolean isSuccess) {
        if (isSuccess) {
            friendStatusLabel.setStyle("-fx-text-fill: green;");
        } else {
            friendStatusLabel.setStyle("-fx-text-fill: red;");
        }
        friendStatusLabel.setText(message);
    }

    public void postQuestion(javafx.event.ActionEvent actionEvent) {
        postQuestionFunc();
    }
}