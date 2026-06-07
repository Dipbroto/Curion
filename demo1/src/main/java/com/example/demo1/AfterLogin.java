package com.example.demo1;

import com.example.demo1.model.Question;
import com.example.demo1.network.Client;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.Type;
import java.time.LocalDateTime;
import javafx.scene.control.ScrollPane;

import java.time.format.DateTimeFormatter;
import java.util.*;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class AfterLogin {
    public AfterLogin() {}

    @FXML
    private Button Profile;
    @FXML
    private Button Home;
    @FXML
    private Button AskQuestion;

    @FXML
    private List<Question> updatedQuestions = new ArrayList<>();

    @FXML
    private TextField usernameFilter;
    @FXML
    private String currentFilter = null;

    @FXML
    private VBox questionContainer;

    @FXML
    private ScrollPane scrollPane;

    @FXML
    private volatile boolean refreshPaused = false;
    ScheduledExecutorService executor;

    private final Gson gson = new GsonBuilder().registerTypeAdapter(LocalDateTime.class, new com.example.demo1.model.LocalDateTimeAdapter()).setPrettyPrinting().create();

    @FXML
    public void initialize() {
        scrollPane.viewportBoundsProperty().addListener((obs, oldBounds, newBounds) -> {
            questionContainer.setPrefWidth(newBounds.getWidth());
        });
        loadAndDisplayQuestions();
        executor = Executors.newSingleThreadScheduledExecutor();
        executor.scheduleAtFixedRate(() -> {
            if(!refreshPaused) {
                Platform.runLater(this::loadAndDisplayQuestions);
            }
        }, 1, 1, TimeUnit.SECONDS);
    }

    @FXML
    private void applyUsernameFilter() {
        currentFilter = usernameFilter.getText().trim();
        if (currentFilter.isEmpty()) {
            currentFilter = null;
        }
        loadAndDisplayQuestions();
    }

    @FXML
    private void clearFilter() {
        usernameFilter.clear();
        currentFilter = null;
        loadAndDisplayQuestions();
    }

    private void loadAndDisplayQuestions() {
        new Thread(() -> {
            String response;

            if (currentFilter != null && !currentFilter.isEmpty()) {
                JsonObject request = new JsonObject();
                request.addProperty("username", currentFilter);
                response = Client.request("GET_USER_QUESTIONS", request.toString());
            } else {
                response = Client.request("GET_QUESTIONS", null);
            }

            if (response == null) return;

            Type listType = new TypeToken<List<Question>>(){}.getType();
            List<Question> newQuestions = gson.fromJson(response, listType);

            if (!questionChangeFlag(newQuestions, updatedQuestions)) {
                return;
            }

            updatedQuestions = newQuestions;

            Platform.runLater(() -> {
                questionContainer.getChildren().clear();

                newQuestions.sort(Comparator.comparingInt(Question::getUpvotes).reversed().thenComparing(Comparator.comparing(Question::getTimestamp).reversed()));

                for (Question q : newQuestions) {
                    questionContainer.getChildren().add(createQuestionNode(q));
                }

                if (currentFilter != null) {
                    Label filterLabel = new Label("Showing questions by: " + currentFilter);
                    filterLabel.setStyle("-fx-font-style: italic; -fx-padding: 0 0 10 0;");
                    questionContainer.getChildren().add(0, filterLabel);
                }
            });
        }).start();
    }

    private boolean questionChangeFlag(List<Question> newList, List<Question> oldList) {
        if (newList.size() != oldList.size()) return true;

        for (int i = 0; i < newList.size(); i++) {
            Question newQ = newList.get(i);
            Question oldQ = oldList.get(i);
            if (newQ.id != oldQ.id || newQ.upvotes != oldQ.upvotes || !newQ.getReplies().equals(oldQ.getReplies())) {
                return true;
            }
        }
        return false;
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
                        loadAndDisplayQuestions();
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
                        loadAndDisplayQuestions();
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
            refreshPaused = visible;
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
                            loadAndDisplayQuestions();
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
                    request.addProperty("isUpvote", false);
                    request.addProperty("voteValue", -1);

                    String response = Client.request("VOTE_REPLY", request.toString());

                    Platform.runLater(() -> {
                        if (response != null && (response.equals("success") || response.equals("nochange"))) {
                            loadAndDisplayQuestions();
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
        replyField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (isFocused) {
                refreshPaused = true;
            } else {
                refreshPaused = false;
            }
        });
        Button sendReply = new Button("Send");
        sendReply.getStyleClass().add("send-reply-button");
        sendReply.setOnAction(e -> {
            String replyText = replyField.getText().trim();
            if (!replyText.isEmpty()) {
                Question.Reply newReply = new Question.Reply(Session.loggedInUsername, replyText);
                String payload = gson.toJson(newReply);
                new Thread(() -> {
                    String response = Client.request("ADD_REPLY:" + question.getId(), payload);
                    Platform.runLater(() -> {
                        if (response != null && response.equals("success")) {
                            replyField.clear();
                            loadAndDisplayQuestions();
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

        box.getChildren().addAll(questionText,authorLabel,timeLabel, actions, repliesBox);
        return box;
    }

    private void clickProfile() throws IOException {
        shutdownExecutor();
        new Main().changeScene("fxml_files/profile.fxml");
    }
    private void clickAskAQuestion() throws IOException {
        shutdownExecutor();
        new Main().changeScene("fxml_files/AskAQuestion.fxml");
    }
    public void showProfile(javafx.event.ActionEvent actionEvent) throws IOException {
        clickProfile();
    }
    public void showAskAQuestion(javafx.event.ActionEvent actionEvent) throws IOException {
        clickAskAQuestion();
    }

    public void shutdownExecutor() {
        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
        }
    }
}
