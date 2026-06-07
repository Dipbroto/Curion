package com.example.demo1;

import java.time.LocalDateTime;

public class FriendRequest {
    public String from;
    public String to;
    public LocalDateTime timestamp;

    public FriendRequest(String from, String to,LocalDateTime timestamp) {
        this.from = from;
        this.to = to;
        this.timestamp = timestamp;
    }
}
