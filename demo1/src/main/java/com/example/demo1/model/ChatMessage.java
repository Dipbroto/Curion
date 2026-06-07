package com.example.demo1.model;

public class ChatMessage {
    public String from, to, content;
    public long timestamp;
    public ChatMessage(){}
    public ChatMessage(String from, String to, String content, long timestamp) {
        this.from = from;
        this.to = to;
        this.content = content;
        this.timestamp = timestamp;
    }
}

