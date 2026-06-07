package com.example.demo1;

import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.time.format.DateTimeFormatter;

import com.example.demo1.model.Question;
import com.example.demo1.network.Client;
import com.google.gson.*;

import com.google.gson.reflect.TypeToken;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

import java.util.*;

import com.example.demo1.model.LocalDateTimeAdapter;
import java.time.LocalDateTime;

import javafx.stage.Stage;

public class Profile {

    @FXML
    private Text emailText;

    @FXML
    private Text welcomeText;


    @FXML private Text questionCountText;
    @FXML private Text replyCountText;

    @FXML private Button myQuestionsBtn;
    @FXML private Button myRepliesBtn;
    private boolean showingQuestions = true;

    @FXML
    private VBox questionContainer;

    Gson gson = new GsonBuilder()
            .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
            .create();

    private static final String FRIEND_REQUESTS_DIR = "friend_requests";

    @FXML
    public void initialize() {
        String username = Session.loggedInUsername;
        String email = Session.loggedInEmail;
        welcomeText.setText("Welcome, " + username + "!");
        emailText.setText("Email: " + email);
        loadUserStats();
        showMyQuestions();
    }

    private void loadUserStats() {
        new Thread(() -> {
            JsonObject request = new JsonObject();
            request.addProperty("username", Session.loggedInUsername);

            String response = Client.request("GET_USER_STATS", request.toString());

            Platform.runLater(() -> {
                if (response != null && !response.startsWith("error")) {
                    JsonObject stats = gson.fromJson(response, JsonObject.class);
                    questionCountText.setText(stats.get("questionCount").getAsString());
                    replyCountText.setText(stats.get("replyCount").getAsString());
                }
            });
        }).start();
    }

    @FXML
    private void showMyQuestions() {
        showingQuestions = true;
        updateTabStyles();
        loadUserQuestions(Session.loggedInUsername);
    }

    private void loadQuestionsUserRepliedTo(String username) {
        new Thread(() -> {
            JsonObject request = new JsonObject();
            request.addProperty("username", username);

            String response = Client.request("GET_USER_REPLIES", request.toString());

            Platform.runLater(() -> {
                questionContainer.getChildren().clear();
                if (response != null && !response.startsWith("error")) {
                    Type listType = new TypeToken<List<Question>>(){}.getType();
                    List<Question> questions = gson.fromJson(response, listType);

                    if (questions != null) {
                        for (Question q : questions) {
                            Node node = createReplyHighlightNode(q);
                            questionContainer.getChildren().add(node);
                        }
                    }
                }
            });
        }).start();
    }

    private Node createReplyHighlightNode(Question question) {
        VBox box = new VBox(8);
        Label questionText = new Label(question.getQuestionText());
        questionText.setWrapText(true);
        questionText.getStyleClass().add("question-text");

        Label authorLabel = new Label("Asked by: " + question.getUsername());
        authorLabel.getStyleClass().add("author-label");

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm:ss a");
        Label timeLabel = new Label("Asked on: " + question.getTimestamp().format(formatter));
        timeLabel.getStyleClass().add("timestamp-label");

        box.getChildren().addAll(questionText, authorLabel, timeLabel);

        for (Question.Reply reply : question.getReplies()) {
            if (reply.author.equals(Session.loggedInUsername)) {
                VBox replyBox = new VBox(5);
                replyBox.setStyle("-fx-background-color: #fff9e6; -fx-padding: 10; -fx-background-radius: 6;");

                Label replyContent = new Label("\"" + reply.content + "\"");
                replyContent.setWrapText(true);
                replyContent.setStyle("-fx-font-size: 16px; -fx-text-fill: red;");

                Label replyTime = new Label("Replied on: " + reply.timestamp.format(formatter));
                replyTime.setStyle("-fx-font-style: italic; -fx-font-size: 12px;");

                Label replyVotes = new Label("Upvotes: " + reply.upvotes);
                replyVotes.setStyle("-fx-font-size: 12px; -fx-text-fill: #666;");

                replyBox.getChildren().addAll(replyContent, replyTime, replyVotes);
                box.getChildren().add(replyBox);
            }
        }

        return box;
    }


    @FXML
    private void showMyReplies () {
        showingQuestions = false;
        updateTabStyles();
        loadQuestionsUserRepliedTo(Session.loggedInUsername);
    }

    private void updateTabStyles() {
        myQuestionsBtn.setStyle(showingQuestions ? "-fx-border-color: #4361ee; -fx-text-fill: #4361ee;" : "");
        myRepliesBtn.setStyle(!showingQuestions ? "-fx-border-color: #4361ee; -fx-text-fill: #4361ee;" : "");
    }

    private void loadUserQuestions(String username) {
        questionContainer.getChildren().clear();

        new Thread(() -> {
            JsonObject request = new JsonObject();
            request.addProperty("username", username);

            String response = Client.request("GET_USER_QUESTIONS", request.toString());

            Platform.runLater(() -> {
                if (response == null) {
                    showErrorAlert("Error", "Server unavailable");
                    return;
                }

                if (response.startsWith("error")) {
                    showErrorAlert("Error", response.substring(6));
                    return;
                }

                try {
                    Type questionListType = new TypeToken<List<Question>>(){}.getType();
                    List<Question> questions = gson.fromJson(response, questionListType);

                    if (questions == null || questions.isEmpty()) {
                        Label noQuestions = new Label("No questions found");
                        noQuestions.getStyleClass().add("no-questions-label");
                        questionContainer.getChildren().add(noQuestions);
                        return;
                    }

                    for (Question q : questions) {
                        Node node = createQuestionNode(q);
                        questionContainer.getChildren().add(node);
                    }

                } catch (Exception e) {
                    showErrorAlert("Error", "Invalid response from server");
                    e.printStackTrace();
                }
            });
        }).start();
    }

    private Node createQuestionNode(Question question) {
        VBox box = new VBox();
        box.setSpacing(5);
        box.getStyleClass().add("question-box");
        Label questionText = new Label(question.getQuestionText());
        questionText.setWrapText(true);
        questionText.getStyleClass().add("question-text");

        Label authorLabel = new Label("Asked by: " + question.getUsername());
        authorLabel.getStyleClass().add("author-label");

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm:ss a");
        Label timeLabel = new Label("Asked on: " + question.getTimestamp().format(formatter));
        timeLabel.getStyleClass().add("timestamp-label");

        Label voteLabel = new Label("Upvotes: " + question.getUpvotes());
        voteLabel.getStyleClass().add("vote-label");

        Button up = new Button("↑");
        up.getStyleClass().add("vote-button");
        up.setOnAction(e -> {
            new Thread(() -> {
                String response = Client.request("UPVOTE_QUESTION:" + question.getId(), Session.loggedInUsername);
                Platform.runLater(() -> {
                    if (response != null && response.equals("success")) {
                        loadUserQuestions(Session.loggedInUsername);
                    }
                });
            }).start();
        });

        Button down = new Button("↓");
        down.getStyleClass().add("vote-button");
        down.setOnAction(e -> {
            new Thread(() -> {
                String response = Client.request("DOWNVOTE_QUESTION:" + question.getId(), Session.loggedInUsername);
                Platform.runLater(() -> {
                    if (response != null && response.equals("success")) {
                        loadUserQuestions(Session.loggedInUsername);
                    }
                });
            }).start();
        });

        Button replyToggle = new Button("Replies ▾");
        replyToggle.getStyleClass().add("reply-toggle-button");
        VBox repliesBox = new VBox(5);
        repliesBox.setVisible(false);
        repliesBox.setManaged(false);
        repliesBox.getStyleClass().add("replies-box");
        replyToggle.setOnAction(e -> {
            boolean visible = !repliesBox.isVisible();
            repliesBox.setVisible(visible);
            replyToggle.setText(visible ? "Replies ▴" : "Replies ▾");
            repliesBox.setManaged(visible);
        });

        for (Question.Reply reply : question.getReplies()) {
            VBox replyBox = new VBox(3);
            replyBox.getStyleClass().add("reply-box");

            Label replyAuthor = new Label("Replied by: " + reply.author);
            replyAuthor.getStyleClass().add("reply-author");

            Label replyTime = new Label("Replied on: " + reply.timestamp.format(formatter));
            replyTime.getStyleClass().add("reply-time");

            Label replyContent = new Label("\"" + reply.content + "\"");
            replyContent.setWrapText(true);
            replyContent.setStyle("-fx-font-size: 16px; -fx-text-fill: red;");

            Label replyVotes = new Label(" (" + reply.upvotes + "↑)");
            replyVotes.getStyleClass().add("reply-votes");

            Button replyUp = new Button("↑");
            replyUp.getStyleClass().add("vote-button");
            replyUp.setOnAction(e2 -> {
                new Thread(() -> {
                    JsonObject request = new JsonObject();
                    request.addProperty("questionId", question.getId());
                    request.addProperty("replyAuthor", reply.author);
                    request.addProperty("replyTimestamp", reply.timestamp.toString());
                    request.addProperty("voterUsername", Session.loggedInUsername);
                    request.addProperty("isUpvote", true);
                    request.addProperty("voteValue", 1);

                    String response = Client.request("VOTE_REPLY", request.toString());

                    Platform.runLater(() -> {
                        if (response != null && (response.equals("success") || response.equals("nochange"))) {
                            loadUserQuestions(Session.loggedInUsername);
                        }
                    });
                }).start();
            });

            Button replyDown = new Button("↓");
            replyDown.getStyleClass().add("vote-button");
            replyDown.setOnAction(e2 -> {
                new Thread(() -> {
                    JsonObject request = new JsonObject();
                    request.addProperty("questionId", question.getId());
                    request.addProperty("replyAuthor", reply.author);
                    request.addProperty("replyTimestamp", reply.timestamp.toString());
                    request.addProperty("voterUsername", Session.loggedInUsername);
                    request.addProperty("isUpvote", true);
                    request.addProperty("voteValue", -1);

                    String response = Client.request("VOTE_REPLY", request.toString());

                    Platform.runLater(() -> {
                        if (response != null && (response.equals("success") || response.equals("nochange"))) {
                            loadUserQuestions(Session.loggedInUsername);
                        }
                    });
                }).start();
            });

            HBox voteRow = new HBox(5, replyVotes, replyUp, replyDown);
            voteRow.setAlignment(Pos.CENTER_LEFT);
            replyBox.getChildren().addAll(replyAuthor, replyTime, replyContent, voteRow);
            repliesBox.getChildren().add(replyBox);
        }

        TextField replyField = new TextField();
        replyField.setPromptText("Write a reply...");
        replyField.getStyleClass().add("reply-field");
        Button sendReply = new Button("Send");
        sendReply.getStyleClass().add("send-reply-button");
        sendReply.setOnAction(e -> {
            String replyText = replyField.getText().trim();
            if (!replyText.isEmpty()) {
                new Thread(() -> {
                    JsonObject request = new JsonObject();
                    request.addProperty("questionId", question.getId());
                    request.addProperty("author", Session.loggedInUsername);
                    request.addProperty("content", replyText);
                    String response = Client.request("ADD_REPLY", request.toString());
                    Platform.runLater(() -> {
                        if (response != null && response.equals("success")) {
                            replyField.clear();
                            loadUserQuestions(Session.loggedInUsername);
                        }
                    });
                }).start();
            }
        });

        HBox replyInputRow = new HBox(5, replyField, sendReply);
        replyInputRow.getStyleClass().add("reply-input-row");
        repliesBox.getChildren().add(replyInputRow);
        HBox actions = new HBox(10, up, down, voteLabel, replyToggle);
        actions.getStyleClass().add("question-actions");

        box.getChildren().addAll(questionText, authorLabel, timeLabel, actions, repliesBox);
        return box;
    }

    private void saveQuestion(Question q) {
        try (FileWriter writer = new FileWriter(q.getFileRef())) {
            gson.toJson(q, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void logoutfunc() {
        Session.loggedInUsername = null;
        Session.loggedInEmail = null;
        try {
            new Main().changeScene("fxml_files/login.fxml");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void goHome() throws IOException {
        new Main().changeScene("fxml_files/afterLogin.fxml");
    }

    @FXML
    private void viewFriends() {
        String currentUser = Session.loggedInUsername;

        new Thread(() -> {
            JsonObject request = new JsonObject();
            request.addProperty("username", currentUser);

            String response = Client.request("GET_FRIENDS", request.toString());

            Platform.runLater(() -> {
                if (response == null) {
                    showErrorAlert("Error", "Server unavailable");
                    return;
                }

                if (response.startsWith("error")) {
                    showErrorAlert("Error", response.substring(6));
                    return;
                }

                try {
                    JsonObject jsonResponse = JsonParser.parseString(response).getAsJsonObject();
                    JsonArray friendsArray = jsonResponse.getAsJsonArray("friends");

                    if (friendsArray == null || friendsArray.size() == 0) {
                        showErrorAlert("Friends", "You have no friends yet.");
                        return;
                    }

                    VBox container = new VBox(10);
                    container.setPrefWidth(300);

                    for (JsonElement friendElement : friendsArray) {
                        String friend = friendElement.getAsString();
                        HBox row = createFriendRow(currentUser, friend);
                        container.getChildren().add(row);
                    }

                    showFriendsDialog(container);

                } catch (Exception e) {
                    showErrorAlert("Error", "Invalid response from server");
                    e.printStackTrace();
                }
            });
        }).start();
    }

    private HBox createFriendRow(String currentUser, String friend) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);

        Label label = new Label(friend);
        Button messageBtn = new Button("Message");
        Button removeBtn = new Button("Remove");

        messageBtn.setOnAction(e -> openChatWindow(friend));

        removeBtn.setOnAction(e -> {
            new Thread(() -> {
                JsonObject request = new JsonObject();
                request.addProperty("user1", currentUser);
                request.addProperty("user2", friend);

                String response = Client.request("REMOVE_FRIEND", request.toString());

                Platform.runLater(() -> {
                    if (response != null && response.equals("success")) {
                        viewFriends();
                        showInfoAlert("Removed", "You are no longer friends with " + friend + ".");
                    } else {
                        showErrorAlert("Failed", "Could not remove friend: " +
                                (response != null ? response : "No response"));
                    }
                });
            }).start();
        });

        row.getChildren().addAll(label, messageBtn, removeBtn);
        return row;
    }

    private void openChatWindow(String friend) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("fxml_files/ChatWindow.fxml"));
            Parent chatPane = loader.load();
            ChatWindow chatController = loader.getController();
            chatController.chatInitialization(friend);

            Stage chatStage = new Stage();
            chatStage.setScene(new Scene(chatPane));
            chatStage.setTitle("Chat with " + friend);
            chatStage.show();
        } catch (IOException ex) {
            showErrorAlert("Error", "Could not open chat window.");
            ex.printStackTrace();
        }
    }

    private void showFriendsDialog(VBox content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Your Friends");
        alert.setHeaderText(null);
        alert.getDialogPane().setContent(scroll);
        alert.showAndWait();
    }


    @FXML
    private void viewFriendRequests() {
        String currentUser = Session.loggedInUsername;

        new Thread(() -> {
            JsonObject request = new JsonObject();
            request.addProperty("username", currentUser);

            String response = Client.request("GET_FRIEND_REQUESTS", request.toString());

            Platform.runLater(() -> {
                if (response == null) {
                    showErrorAlert("Error", "Server unavailable");
                    return;
                }

                if (response.startsWith("error")) {
                    showErrorAlert("Error", response.substring(6));
                    return;
                }

                try {
                    JsonArray requestsArray = JsonParser.parseString(response).getAsJsonArray();

                    if (requestsArray == null || requestsArray.size() == 0) {
                        showErrorAlert("No Requests", "You have no incoming friend requests.");
                        return;
                    }

                    VBox container = new VBox(10);
                    container.setPrefWidth(300);

                    for (JsonElement requestElement : requestsArray) {
                        JsonObject reqObj = requestElement.getAsJsonObject();
                        String fromUser = reqObj.get("from").getAsString();
                        HBox row = createRequestRow(fromUser, currentUser);
                        container.getChildren().add(row);
                    }

                    showRequestsDialog(container);

                } catch (Exception e) {
                    showErrorAlert("Error", "Invalid response from server");
                    e.printStackTrace();
                }
            });
        }).start();
    }

    private HBox createRequestRow(String fromUser, String currentUser) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);

        Label label = new Label("From: " + fromUser);
        Button accept = new Button("Accept");
        Button reject = new Button("Reject");

        accept.setOnAction(e -> handleRequestAction("ACCEPT_REQUEST", fromUser, currentUser, row));
        reject.setOnAction(e -> handleRequestAction("REJECT_REQUEST", fromUser, currentUser, row));

        row.getChildren().addAll(label, accept, reject);
        return row;
    }

    private void handleRequestAction(String action, String fromUser, String currentUser, HBox row) {
        new Thread(() -> {
            JsonObject request = new JsonObject();
            request.addProperty("from", fromUser);
            request.addProperty("to", currentUser);

            String response = Client.request(action, request.toString());

            Platform.runLater(() -> {
                if (response != null && response.equals("success")) {
                    ((VBox)row.getParent()).getChildren().remove(row);
                } else {
                    showErrorAlert("Error", "Failed to process request: " +
                            (response != null ? response : "No response"));
                }
            });
        }).start();
    }

    private void showRequestsDialog(VBox content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Friend Requests");
        alert.setHeaderText(null);
        alert.getDialogPane().setContent(scroll);
        alert.showAndWait();
    }

    private void showInfoAlert(String title, String message) {
        Alert info = new Alert(Alert.AlertType.INFORMATION);
        info.setTitle(title);
        info.setHeaderText(null);
        info.setContentText(message);
        info.show();
    }

    private void showErrorAlert(String title, String message) {
        Alert errorAlert = new Alert(Alert.AlertType.ERROR);
        errorAlert.setTitle(title);
        errorAlert.setHeaderText(null);
        errorAlert.setContentText(message);
        errorAlert.show();
    }

    private void handleFileError(Exception e) {
        System.err.println("Error in user data operations: " + e.getMessage());
        e.printStackTrace();
        showErrorAlert("Error", "An error occurred while processing user data. Check console for details.");
    }

    public void logout(javafx.event.ActionEvent actionEvent) throws IOException {
        logoutfunc();
    }

    public void home(javafx.event.ActionEvent actionEvent) throws IOException {
        goHome();
    }
}