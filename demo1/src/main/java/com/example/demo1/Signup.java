package com.example.demo1;

import com.example.demo1.model.User;
import com.example.demo1.network.Client;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.io.IOException;

public class Signup {

    @FXML
    private TextField username;

    @FXML
    private TextField username1;

    @FXML
    private PasswordField password;

    @FXML
    private Label wrongLogin;

    private final Gson gson = new GsonBuilder().registerTypeAdapter(java.time.LocalDateTime.class, new com.example.demo1.model.LocalDateTimeAdapter()).setPrettyPrinting().create();

    @FXML
    public void afterSignup() throws IOException {
        String uname = username.getText().trim();
        String email = username1.getText().trim();
        String pass = password.getText().trim();

        if (uname.isEmpty() || email.isEmpty() || pass.isEmpty()) {
            wrongLogin.setText("Please fill all fields!");
            return;
        }

        User newUser = new User(uname, email, pass);
        String jsonString = "{\"type\": \"user\", \"data\": " + gson.toJson(newUser) + "}";

        wrongLogin.setText("Registering...");
        new Thread(() -> {
            String response = Client.request("SIGNUP", jsonString);
            javafx.application.Platform.runLater(() -> {
                if (response == null) {
                    wrongLogin.setText("Signup failed. Server did not respond.");
                } else if (response.startsWith("error")) {
                    wrongLogin.setText(response.substring(6));
                } else if (response.equals("success")) {
                    wrongLogin.setText("Signup successful! Logging in...");
                    Session.loggedInUsername = uname;
                    Session.loggedInEmail = email;
                    try {
                        new Main().changeScene("fxml_files/afterLogin.fxml");
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                } else {
                    wrongLogin.setText(response);
                }
            });
        }).start();
    }

    @FXML
    public void loginPage() throws IOException {
        new Main().changeScene("fxml_files/login.fxml");
    }
}