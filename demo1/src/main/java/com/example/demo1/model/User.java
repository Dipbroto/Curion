package com.example.demo1.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class User {
    public String username;
    public String password;
    public String email;
    public LocalDateTime registrationDate;
    public List<String> friends;
    public List<String> friendRequests;
    public List<String> sentFriendRequests;

    public User(String username, String email, String password) {
        this.username = username;
        this.password = password;
        this.email = email;
        this.registrationDate = LocalDateTime.now();
        this.friends = new ArrayList<>();
        this.friendRequests = new ArrayList<>();
        this.sentFriendRequests = new ArrayList<>();
    }

    public User() {
        this.friends = new ArrayList<>();
        this.friendRequests = new ArrayList<>();
        this.sentFriendRequests = new ArrayList<>();
    }

    public String getUsername() {
        return username;
    }
    public String getPassword() {
        return password;
    }

    public void setUsername(String username) {
        this.username = username;
    }
    public void setPassword(String password) {
        this.password = password;
    }
}