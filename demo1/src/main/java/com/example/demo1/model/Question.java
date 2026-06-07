package com.example.demo1.model;

import com.google.gson.annotations.Expose;

import java.io.File;
import java.time.LocalDateTime;
import java.util.*;

public class Question {
    public int id;
    public String username;
    public String question;
    public LocalDateTime timestamp;
    public int upvotes;
    public Map<String, Integer> userVotes;

    @Expose(serialize = false, deserialize = false)
    private transient File fileRef;

    public List<Reply> replies;


    public Question() {
        this.userVotes = new HashMap<>();
        this.replies = new ArrayList<>();
    }

    public Question(int id, String username, String questionText) {
        this();
        this.id = id;
        this.username = username;
        this.question = questionText;
        this.timestamp = LocalDateTime.now();
        this.upvotes = 0;
    }

    public Question(Question other) {
        this();
        this.id = other.id;
        this.username = other.username;
        this.question = other.question;
        this.timestamp = other.timestamp;
        this.upvotes = other.upvotes;
        this.fileRef = other.fileRef;
        this.replies = other.replies != null ? new ArrayList<>(other.replies) : new ArrayList<>();
        this.userVotes = other.userVotes != null ? new HashMap<>(other.userVotes) : new HashMap<>();
    }

    public int getUpvotes() {
        return upvotes;
    }
    public LocalDateTime getTimestamp() {
        return timestamp;
    }
    public String getQuestionText() {
        return question;
    }
    public String getUsername() {
        return username;
    }

    public File getFileRef() {
        return fileRef;
    }

    public int getId() {
        return id;
    }

    public static class Reply {
        public String author;
        public String content;
        public LocalDateTime timestamp;
        public int upvotes;
        public Map<String, Integer> userVotes;

        public Reply() {
            this.userVotes = new HashMap<>();
        }

        public Reply(String author, String content) {
            this();
            this.author = author;
            this.content = content;
            this.timestamp = LocalDateTime.now();
            this.upvotes = 0;
        }

        public boolean vote(String username, int voteValue) {
            if (voteValue != 1 && voteValue != -1) return false;

            if (this.userVotes == null) {
                this.userVotes = new HashMap<>();
            }

            int previousVote = this.userVotes.getOrDefault(username, 0);

            if (previousVote == voteValue) {
                this.userVotes.put(username, 0);
                this.upvotes -= voteValue;
                return true;
            } else {
                this.userVotes.put(username, voteValue);
                this.upvotes += (voteValue - previousVote);
                return true;
            }
        }
    }

    public List<Reply> getReplies() {
        if (replies == null) {
            replies = new ArrayList<>();
        }
        return replies;
    }

    public void addReply(Reply reply) {
        if (replies == null) {
            replies = new ArrayList<>();
        }
        replies.add(reply);
    }

    public boolean vote(String username, int voteValue) {
        if (voteValue != 1 && voteValue != -1) return false;

        if (this.userVotes == null) {
            this.userVotes = new HashMap<>();
        }

        int previousVote = userVotes.getOrDefault(username, 0);

        if (previousVote == voteValue) {
            userVotes.put(username, 0);
            upvotes -= voteValue;
            return true;
        } else {
            userVotes.put(username, voteValue);
            upvotes += (voteValue - previousVote);
            return true;
        }
    }
}