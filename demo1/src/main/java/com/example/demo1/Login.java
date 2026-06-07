package com.example.demo1;

import com.example.demo1.model.LocalDateTimeAdapter;
import com.example.demo1.model.User;
import com.example.demo1.network.Client;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.util.Duration;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Login {

    @FXML
    private Button login;
    @FXML
    private Label wrongLogin;
    @FXML
    private TextField username;
    @FXML
    private PasswordField password;
    @FXML
    private Button signup;

    private final Gson gson = new GsonBuilder().registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter()).create();

    @FXML
    public void userLogin(javafx.event.ActionEvent actionEvent) throws IOException {
        checkLogin();
    }

    private void checkLogin() throws IOException {
        String uname = username.getText().trim();
        String pass = password.getText().trim();

        if (uname.isEmpty() || pass.isEmpty()) {
            wrongLogin.setText("Please enter both username and password.");
            pauseTimer();
            return;
        }

        JsonObject request = new JsonObject();
        request.addProperty("username", uname);
        request.addProperty("password", pass);

        wrongLogin.setText("Logging in...");
        new Thread(() -> {
            String response = Client.request("LOGIN", request.toString());
            javafx.application.Platform.runLater(() -> {
                if (response == null) {
                    wrongLogin.setText("Login failed. Server unavailable.");
                    return;
                }

                if (response.startsWith("error")) {
                    wrongLogin.setText(response.substring(6));
                    return;
                }

                Gson gson = new GsonBuilder().registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter()).create();

                try {
                    User user = gson.fromJson(response, User.class);
                    Session.loggedInUsername = user.username;
                    Session.loggedInEmail = user.email;
                    wrongLogin.setText("Login successful!");
                    new Main().changeScene("fxml_files/afterLogin.fxml");
                } catch (Exception e) {
                    wrongLogin.setText("Invalid response from server.");
                    e.printStackTrace();
                }
            });
        }).start();
    }


    @FXML
    public void userSignup(javafx.event.ActionEvent actionEvent) throws IOException{
        signup();
    }

    private void signup() throws IOException {
        new Main().changeScene("fxml_files/signUp.fxml");
    }

    private void pauseTimer() {
        PauseTransition pause = new PauseTransition(Duration.seconds(2));
        pause.setOnFinished(e -> wrongLogin.setText(""));
        pause.play();
    }
}