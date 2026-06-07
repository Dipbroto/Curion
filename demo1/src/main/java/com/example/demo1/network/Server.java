package com.example.demo1.network;

import com.example.demo1.model.ChatMessage;
import com.example.demo1.model.LocalDateTimeAdapter;
import com.example.demo1.model.Question;
import com.example.demo1.model.User;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import com.example.demo1.FriendRequest;

public class Server {
    private static final int PORT = 50000;
    private static final String QUESTIONS_DIR = "questions";
    private static final String USERS_FILE = "users/users.json";
    private static final String FRIEND_REQUESTS_DIR = "friend_requests";
    private static final String MESSAGES_DIR = "messages";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter()).create();

    public static void main(String[] args) {
        new File(QUESTIONS_DIR).mkdirs();
        new File("users").mkdirs();
        new File(FRIEND_REQUESTS_DIR).mkdirs();
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Server started on port " + PORT);

            while (true) {
                Socket client = serverSocket.accept();
                new Thread(() -> handleClient(client)).start();
            }
        } catch (IOException e) {
            System.err.println("Server startup failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void handleClient(Socket client) {
        System.out.println("Client connected: " + client.getInetAddress());

        try (BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));
             PrintWriter out = new PrintWriter(client.getOutputStream(), true)) {

            String command = in.readLine();
            if (command == null) {
                return;
            }
            StringBuilder stringBuilder = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null && !line.isEmpty()) {
                if (stringBuilder.length() > 0) {
                    stringBuilder.append("\n");
                }
                stringBuilder.append(line);
            }
            String jsonString = stringBuilder.toString();
            switch (command.split(":")[0]) {
                case "LOGIN":
                    handleLogin(jsonString, out);
                    break;
                case "GET_QUESTIONS":
                    sendAllQuestions(out);
                    break;
                case "POST_QUESTION":
                    saveQuestion(jsonString, out);
                    break;
                case "GET_FRIENDS":
                    handleGetFriends(jsonString, out);
                    break;
                case "VOTE_REPLY":
                    handleVoteReply(jsonString, out);
                    break;
                case "REMOVE_FRIEND":
                    handleRemoveFriend(jsonString, out);
                    break;
                case "GET_FRIEND_REQUESTS":
                    handleGetFriendRequests(jsonString, out);
                    break;
                case "ACCEPT_REQUEST":
                    handleAcceptRequest(jsonString, out);
                    break;
                case "GET_USER_STATS":
                    handleGetUserStats(jsonString, out);
                    break;
                case "GET_USER_REPLIES":
                    handleGetUserReplies(jsonString, out);
                    break;
                case "REJECT_REQUEST":
                    handleRejectRequest(jsonString, out);
                    break;
                case "ADD_REPLY": handleAddReply(command, jsonString, out); break;
                case "UPDATE_QUESTION":
                    updateQuestion(jsonString, out);
                    break;
                case "GET_USER_QUESTIONS":
                    handleGetUserQuestions(jsonString, out);
                    break;
                case "SIGNUP":
                    handleSignup(jsonString, out);
                    break;
                case "SEND_FRIEND_REQUEST":
                    handleFriendRequest(jsonString, out);
                    break;
                case "SEND_MESSAGE":
                    handleSendMessage(jsonString, out);
                    break;
                case "GET_MESSAGES_WITH":
                    handleGetMessages(jsonString, out);
                    break;
                case "FIND_USER":
                    handleFindUser(jsonString, out);
                    break;
                case "UPVOTE_QUESTION":
                    handleVote(command, jsonString, out, +1);
                    break;
                case "DOWNVOTE_QUESTION":
                    handleVote(command, jsonString, out, -1);
                    break;
                default:
                    out.println("error: Unknown command");
            }

        } catch (IOException e) {
            System.err.println(e.getMessage());
        } finally {
            try {
                client.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private synchronized static void handleGetUserStats(String jsonStringload, PrintWriter out) {
        try {
            JsonObject request = GSON.fromJson(jsonStringload, JsonObject.class);
            String username = request.get("username").getAsString();

            int questionCount = 0;
            int replyCount = 0;

            File questionsDir = new File(QUESTIONS_DIR);
            File[] questionFiles = questionsDir.listFiles((dir, name) -> name.endsWith(".json"));

            if (questionFiles != null) {
                for (File file : questionFiles) {
                    try (FileReader reader = new FileReader(file)) {
                        Question q = GSON.fromJson(reader, Question.class);
                        if (q != null && q.username.equals(username)) {
                            questionCount++;
                        }
                    }
                }
            }

            if (questionFiles != null) {
                for (File file : questionFiles) {
                    try (FileReader reader = new FileReader(file)) {
                        Question q = GSON.fromJson(reader, Question.class);
                        if (q != null && q.replies != null) {
                            replyCount += (int) q.replies.stream().filter(r -> r.author.equals(username)).count();
                        }
                    }
                }
            }

            JsonObject response = new JsonObject();
            response.addProperty("questionCount", questionCount);
            response.addProperty("replyCount", replyCount);
            out.println(GSON.toJson(response));

        } catch (Exception e) {
            out.println("error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private synchronized static void handleGetUserReplies(String jsonPayload, PrintWriter out) {
        try {
            JsonObject request = GSON.fromJson(jsonPayload, JsonObject.class);
            String username = request.get("username").getAsString();

            File questionsDir = new File(QUESTIONS_DIR);
            File[] files = questionsDir.listFiles((dir, name) -> name.endsWith(".json"));

            List<Question> questionsWithUserReplies = new ArrayList<>();
            if (files != null) {
                for (File file : files) {
                    try (FileReader reader = new FileReader(file)) {
                        Question q = GSON.fromJson(reader, Question.class);
                        if (q != null && q.replies != null && q.replies.stream().anyMatch(r -> r.author.equals(username))) {
                            Question filtered = new Question(q);
                            filtered.replies = q.replies.stream().filter(r -> r.author.equals(username)).collect(Collectors.toList());
                            questionsWithUserReplies.add(filtered);
                        }
                    }
                }
            }

            questionsWithUserReplies.sort(Comparator.comparing(
                    q -> q.replies.get(0).timestamp,
                    Comparator.reverseOrder()
            ));

            out.println(GSON.toJson(questionsWithUserReplies));

        } catch (Exception e) {
            out.println("error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private synchronized static void sendAllQuestions(PrintWriter out) {
        File dir = new File(QUESTIONS_DIR);
        File[] files = dir.listFiles((d, name) -> name.endsWith(".json"));
        if (files == null || files.length == 0) {
            out.println("[]");
            return;
        }
        Map<Integer, Question> questionMap = new HashMap<>();
        for (File file : files) {
            try (FileReader reader = new FileReader(file)) {
                Question q = GSON.fromJson(reader, Question.class);
                if (q != null) {
                    questionMap.put(q.getId(), q);
                }
            } catch (IOException | JsonSyntaxException e) {
                System.err.println(e.getMessage());
            }
        }
        String jsonResponse = GSON.toJson(new ArrayList<>(questionMap.values()));
        out.println(jsonResponse);
    }

    private synchronized static void saveQuestion(String json, PrintWriter out) {
        if (json == null || json.isEmpty()) {
            out.println("error: Empty question file");
            return;
        }
        try {
            Question question = GSON.fromJson(json, Question.class);
            if (question == null || question.getId() == 0) {
                out.println("error: Invalid question data");
                return;
            }
            File dir = new File(QUESTIONS_DIR);
            if (!dir.exists() && !dir.mkdirs()) {
                out.println("error: Cannot create questions directory");
                return;
            }
            String fileName = "question_" + question.getId() + ".json";
            File file = new File(dir, fileName);
            try (FileWriter writer = new FileWriter(file)) {
                writer.write(json);
                writer.flush();
            }
            out.println("success");
        } catch (com.google.gson.JsonSyntaxException e) {
            e.printStackTrace();
            out.println("error: Invalid JSON format for question");
        } catch (IOException e) {
            e.printStackTrace();
            out.println("error: Server IO error saving question");
        }
    }

    private synchronized static void updateQuestion(String json, PrintWriter out) {
        if (json == null || json.isEmpty()) {
            out.println("error: Empty update payload");
            return;
        }
        try {
            Question question = GSON.fromJson(json, Question.class);
            if (question == null || question.getId() == 0) {
                out.println("error: Invalid question data for update");
                return;
            }
            String fileName = "question_" + question.getId() + ".json";
            File file = new File(QUESTIONS_DIR, fileName);
            if (!file.exists()) {
                out.println("error: Question not found for update");
                return;
            }
            try (FileWriter writer = new FileWriter(file)) {
                GSON.toJson(question, writer);
            }
            out.println("success");
        } catch (com.google.gson.JsonSyntaxException e) {
            e.printStackTrace();
            out.println("error: Invalid JSON format for update");
        } catch (IOException e) {
            e.printStackTrace();
            out.println("error: Server IO error updating question");
        }
    }

    private synchronized static void handleSignup(String jsonPayload, PrintWriter out) {
        if (jsonPayload == null || jsonPayload.isEmpty()) {
            out.println("error: Empty signup payload");
            return;
        }
        try {
            JsonObject root = GSON.fromJson(jsonPayload, JsonObject.class);
            User newUser = GSON.fromJson(root.getAsJsonObject("data"), User.class);

            if (newUser == null || newUser.username == null || newUser.username.isEmpty() || newUser.password == null || newUser.password.isEmpty()) {
                out.println("error: Invalid signup data (username/password required)");
                return;
            }

            File userFile = new File(USERS_FILE);
            List<User> userList = new ArrayList<>();

            if (userFile.exists()) {
                try (FileReader reader = new FileReader(userFile)) {
                    Type type = new TypeToken<List<User>>(){}.getType();
                    userList = GSON.fromJson(reader, type);
                    if (userList == null) userList = new ArrayList<>();
                } catch (com.google.gson.JsonSyntaxException e) {
                    userList = new ArrayList<>();
                }
            }

            if (userList.stream().anyMatch(u -> u.username.equals(newUser.username))) {
                out.println("error: Username already exists");
                return;
            }

            if (newUser.friends == null) newUser.friends = new ArrayList<>();
            if (newUser.friendRequests == null) newUser.friendRequests = new ArrayList<>();


            userList.add(newUser);
            try (FileWriter writer = new FileWriter(userFile)) {
                GSON.toJson(userList, writer);
                out.println("success");
            }
        } catch (com.google.gson.JsonSyntaxException e) {
            e.printStackTrace();
            out.println("error: Invalid JSON format for signup");
        } catch (IOException e) {
            e.printStackTrace();
            out.println("error: Server IO error during signup");
        } catch (Exception e) {
            e.printStackTrace();
            out.println("error: Server internal error during signup");
        }
    }

    private static void handleSendMessage(String json, PrintWriter out) {
        try {
            ChatMessage message = GSON.fromJson(json, ChatMessage.class);

            if (message.from == null || message.to == null || message.content == null) {
                out.println("error: Missing required fields");
                return;
            }

            new File(MESSAGES_DIR).mkdirs();

            String[] users = {message.from, message.to};
            Arrays.sort(users);
            String conversationDir = users[0] + "_" + users[1];
            File dir = new File(MESSAGES_DIR, conversationDir);
            dir.mkdirs();

            File messageFile = new File(dir, message.timestamp + ".json");
            try (FileWriter writer = new FileWriter(messageFile)) {
                GSON.toJson(message, writer);
                out.println("success");
            }
        } catch (Exception e) {
            out.println("error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void handleGetMessages(String json, PrintWriter out) {
        try {
            JsonObject request = GSON.fromJson(json, JsonObject.class);
            String user1 = request.get("currentUser").getAsString();
            String user2 = request.get("otherUser").getAsString();

            String[] users = {user1, user2};
            Arrays.sort(users);
            File dir = new File(MESSAGES_DIR, users[0] + "_" + users[1]);

            List<ChatMessage> messages = new ArrayList<>();
            if (dir.exists()) {
                File[] messageFiles = dir.listFiles((d, name) -> name.endsWith(".json"));
                if (messageFiles != null) {
                    for (File file : messageFiles) {
                        try (FileReader reader = new FileReader(file)) {
                            messages.add(GSON.fromJson(reader, ChatMessage.class));
                        }
                    }
                }
            }

            messages.sort(Comparator.comparingLong(m -> m.timestamp));
            out.println(GSON.toJson(messages));
        } catch (Exception e) {
            out.println("error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private synchronized static void handleFriendRequest(String json, PrintWriter out) {
        if (json == null || json.isEmpty()) {
            out.println("error: Empty friend request file");
            return;
        }

        try {
            JsonObject requestJson = JsonParser.parseString(json).getAsJsonObject();
            String fromUser = requestJson.get("from").getAsString();
            String toUser = requestJson.get("to").getAsString();

            if (fromUser == null || toUser == null || fromUser.isEmpty() || toUser.isEmpty()) {
                out.println("error: Invalid friend request data");
                return;
            }

            if (fromUser.equals(toUser)) {
                out.println("error: Cannot send request to yourself");
                return;
            }

            FriendRequest req = new FriendRequest(fromUser, toUser, LocalDateTime.now());

            File dir = new File(FRIEND_REQUESTS_DIR);
            if (!dir.exists() && !dir.mkdirs()) {
                out.println("error: Server error");
                return;
            }

            File requestFile = new File(dir, toUser + ".json");
            List<FriendRequest> existingRequests = new ArrayList<>();

            if (requestFile.exists()) {
                try (FileReader reader = new FileReader(requestFile)) {
                    Type listType = new TypeToken<List<FriendRequest>>(){}.getType();
                    existingRequests = GSON.fromJson(reader, listType);
                    if (existingRequests == null) existingRequests = new ArrayList<>();

                    if (existingRequests.stream().anyMatch(r -> r.from.equals(fromUser))) {
                        out.println("error: Friend request already exists");
                        return;
                    }
                }
            }

            existingRequests.add(req);

            try (FileWriter writer = new FileWriter(requestFile)) {
                GSON.toJson(existingRequests, writer);
            }

            File usersFile = new File(USERS_FILE);
            if (!usersFile.exists()) {
                out.println("error: Recipient not found");
                return;
            }

            List<User> allUsers;
            try (FileReader reader = new FileReader(usersFile)) {
                Type userListType = new TypeToken<List<User>>(){}.getType();
                allUsers = GSON.fromJson(reader, userListType);
                if (allUsers == null) {
                    System.err.println("Empty users database");
                    out.println("error: Recipient not found");
                    return;
                }
            }

            boolean recipientFound = false;
            for (User user : allUsers) {
                if (user.username.equals(toUser)) {
                    if (user.friends == null) {
                        user.friends = new ArrayList<>();
                    }

                    if (!user.friends.contains(fromUser)) {
                        user.friendRequests.add(fromUser);
                        recipientFound = true;
                        break;
                    }
                }
            }

            if (!recipientFound) {
                out.println("error: Recipient not found");
                return;
            }

            try (FileWriter writer = new FileWriter(usersFile)) {
                GSON.toJson(allUsers, writer);
            }

            out.println("success");

        } catch (JsonSyntaxException e) {
            out.println("error: Invalid request format");
        } catch (Exception e) {
            out.println("error: Server error");
        }
    }

    private synchronized static void handleLogin(String jsonPayload, PrintWriter out) {
        try {
            JsonObject json = GSON.fromJson(jsonPayload, JsonObject.class);
            String username = json.get("username").getAsString();
            String password = json.get("password").getAsString();

            File userFile = new File(USERS_FILE);
            if (!userFile.exists()) {
                out.println("error: No registered users found.");
                return;
            }

            Type userListType = new TypeToken<List<User>>() {}.getType();
            List<User> users;

            try (FileReader reader = new FileReader(userFile)) {
                users = GSON.fromJson(reader, userListType);
            }

            for (User user : users) {
                if (user.username.equals(username) && user.password.equals(password)) {
                    JsonObject response = new JsonObject();
                    response.addProperty("username", user.username);
                    response.addProperty("email", user.email);
                    out.println(response.toString());
                    return;
                }
            }

            out.println("error: Invalid username or password");
        } catch (Exception e) {
            out.println("error: Server error during login");
            e.printStackTrace();
        }
    }

    private static void handleAddReply(String cmd, String payload, PrintWriter out) {
        try {
            int questionId;
            Question.Reply reply;

            if (cmd.contains(":")) {
                questionId = Integer.parseInt(cmd.split(":")[1]);
                reply = GSON.fromJson(payload, Question.Reply.class);
            } else {
                JsonObject request = GSON.fromJson(payload, JsonObject.class);
                questionId = request.get("questionId").getAsInt();
                reply = new Question.Reply(
                        request.get("author").getAsString(),
                        request.get("content").getAsString()
                );
                if (request.has("timestamp")) {
                    reply.timestamp = LocalDateTime.parse(request.get("timestamp").getAsString());
                }
            }

            File file = new File("questions/question_" + questionId + ".json");
            if (!file.exists()) {
                out.println("error: Question not found");
                return;
            }

            Question q;
            try (FileReader reader = new FileReader(file)) {
                q = GSON.fromJson(reader, Question.class);
                q.addReply(reply);
            }

            try (FileWriter writer = new FileWriter(file)) {
                GSON.toJson(q, writer);
            }

            out.println("success");
        } catch (Exception e) {
            out.println("error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    private synchronized static void handleFindUser(String jsonPayload, PrintWriter out) {
        try {
            JsonObject json = GSON.fromJson(jsonPayload, JsonObject.class);
            String username = json.get("username").getAsString();

            File userFile = new File(USERS_FILE);
            if (!userFile.exists()) {
                out.println("error: No users registered");
                return;
            }

            Type userListType = new TypeToken<List<User>>(){}.getType();
            List<User> users;

            try (FileReader reader = new FileReader(userFile)) {
                users = GSON.fromJson(reader, userListType);
            }

            if (users == null || users.isEmpty()) {
                out.println("error: No users found");
                return;
            }

            for (User user : users) {
                if (user.username.equals(username)) {
                    JsonObject response = new JsonObject();
                    response.addProperty("username", user.username);
                    response.addProperty("email", user.email);
                    out.println(response.toString());
                    return;
                }
            }

            out.println("error: User not found");
        } catch (Exception e) {
            out.println("error: Server error");
            e.printStackTrace();
        }
    }
    private synchronized static void handleGetFriends(String jsonPayload, PrintWriter out) {
        try {
            JsonObject request = GSON.fromJson(jsonPayload, JsonObject.class);
            String username = request.get("username").getAsString();

            File usersFile = new File(USERS_FILE);
            if (!usersFile.exists()) {
                out.println("error: Users not found");
                return;
            }

            List<User> users;
            try (FileReader reader = new FileReader(usersFile)) {
                Type userListType = new TypeToken<List<User>>(){}.getType();
                users = GSON.fromJson(reader, userListType);
            }

            User targetUser = users.stream().filter(u -> u.username.equals(username)).findFirst().orElse(null);

            if (targetUser == null) {
                out.println("error: User not found");
                return;
            }

            JsonObject response = new JsonObject();
            JsonArray friendsArray = new JsonArray();

            if (targetUser.friends != null) {
                targetUser.friends.forEach(friendsArray::add);
            }

            response.add("friends", friendsArray);
            out.println(GSON.toJson(response));

        } catch (Exception e) {
            out.println("error: Server error.");
            e.printStackTrace();
        }
    }
    private synchronized static void handleRemoveFriend(String jsonPayload, PrintWriter out) {
        try {
            JsonObject request = GSON.fromJson(jsonPayload, JsonObject.class);
            String user1 = request.get("user1").getAsString();
            String user2 = request.get("user2").getAsString();

            File usersFile = new File(USERS_FILE);
            if (!usersFile.exists()) {
                out.println("error: Users not found.");
                return;
            }

            List<User> users;
            try (FileReader reader = new FileReader(usersFile)) {
                Type userListType = new TypeToken<List<User>>(){}.getType();
                users = GSON.fromJson(reader, userListType);
            }

            boolean changed = false;
            for (User user : users) {
                if (user.username.equals(user1) && user.friends != null) {
                    changed |= user.friends.remove(user2);
                }
                if (user.username.equals(user2) && user.friends != null) {
                    changed |= user.friends.remove(user1);
                }
            }

            if (!changed) {
                out.println("error: Not friends yet.");
                return;
            }

            try (FileWriter writer = new FileWriter(usersFile)) {
                GSON.toJson(users, writer);
            }

            out.println("success");

        } catch (Exception e) {
            out.println("error: Server error.");
            e.printStackTrace();
        }
    }
    private synchronized static void handleGetFriendRequests(String jsonPayload, PrintWriter out) {
        try {
            JsonObject request = GSON.fromJson(jsonPayload, JsonObject.class);
            String username = request.get("username").getAsString();

            File requestFile = new File(FRIEND_REQUESTS_DIR, username + ".json");
            if (!requestFile.exists()) {
                out.println("[]");
                return;
            }

            List<FriendRequest> requests;
            try (FileReader reader = new FileReader(requestFile)) {
                Type requestListType = new TypeToken<List<FriendRequest>>(){}.getType();
                requests = GSON.fromJson(reader, requestListType);
            }

            if (requests == null || requests.isEmpty()) {
                out.println("[]");
                return;
            }

            JsonArray response = new JsonArray();
            for (FriendRequest req : requests) {
                JsonObject reqJson = new JsonObject();
                reqJson.addProperty("from", req.from);
                reqJson.addProperty("timestamp", req.timestamp.toString());
                response.add(reqJson);
            }

            out.println(GSON.toJson(response));

        } catch (Exception e) {
            out.println("error: Server error.");
            e.printStackTrace();
        }
    }
    private synchronized static void handleAcceptRequest(String jsonPayload, PrintWriter out) {
        try {
            JsonObject request = GSON.fromJson(jsonPayload, JsonObject.class);
            String fromUser = request.get("from").getAsString();
            String toUser = request.get("to").getAsString();

            File requestFile = new File(FRIEND_REQUESTS_DIR, toUser + ".json");
            List<FriendRequest> requests = new ArrayList<>();

            if (requestFile.exists()) {
                try (FileReader reader = new FileReader(requestFile)) {
                    Type requestListType = new TypeToken<List<FriendRequest>>(){}.getType();
                    requests = GSON.fromJson(reader, requestListType);
                }
                requests.removeIf(req -> req.from.equals(fromUser));
                try (FileWriter writer = new FileWriter(requestFile)) {
                    GSON.toJson(requests, writer);
                }
            }

            File usersFile = new File(USERS_FILE);
            List<User> users;
            try (FileReader reader = new FileReader(usersFile)) {
                Type userListType = new TypeToken<List<User>>(){}.getType();
                users = GSON.fromJson(reader, userListType);
            }

            boolean success = false;
            for (User user : users) {
                if (user.username.equals(fromUser)) {
                    if (user.friends == null) user.friends = new ArrayList<>();
                    if (!user.friends.contains(toUser)) {
                        user.friends.add(toUser);
                        success = true;
                    }
                }
                if (user.username.equals(toUser)) {
                    if (user.friends == null) user.friends = new ArrayList<>();
                    if (!user.friends.contains(fromUser)) {
                        user.friends.add(fromUser);
                        success = true;
                    }
                }
            }

            if (!success) {
                out.println("error: Operation failed.");
                return;
            }

            try (FileWriter writer = new FileWriter(usersFile)) {
                GSON.toJson(users, writer);
            }

            out.println("success");

        } catch (Exception e) {
            out.println("error: Server error while accepting request");
            e.printStackTrace();
        }
    }
    private synchronized static void handleRejectRequest(String jsonPayload, PrintWriter out) {
        try {
            JsonObject request = GSON.fromJson(jsonPayload, JsonObject.class);
            String fromUser = request.get("from").getAsString();
            String toUser = request.get("to").getAsString();

            File requestFile = new File(FRIEND_REQUESTS_DIR, toUser + ".json");
            if (!requestFile.exists()) {
                out.println("error: No requests found");
                return;
            }

            List<FriendRequest> requests;
            try (FileReader reader = new FileReader(requestFile)) {
                Type requestListType = new TypeToken<List<FriendRequest>>(){}.getType();
                requests = GSON.fromJson(reader, requestListType);
            }

            if (requests == null || requests.isEmpty()) {
                out.println("error: No requests found");
                return;
            }

            boolean removed = requests.removeIf(req -> req.from.equals(fromUser));

            if (!removed) {
                out.println("error: Request not found");
                return;
            }

            try (FileWriter writer = new FileWriter(requestFile)) {
                GSON.toJson(requests, writer);
            }

            out.println("success");

        } catch (Exception e) {
            out.println("error: Server error while rejecting request");
            e.printStackTrace();
        }
    }
    private synchronized static void handleGetUserQuestions(String jsonPayload, PrintWriter out) {
        try {
            JsonObject request = GSON.fromJson(jsonPayload, JsonObject.class);
            String username = request.get("username").getAsString();

            File questionsDir = new File(QUESTIONS_DIR);
            File[] files = questionsDir.listFiles((dir, name) -> name.endsWith(".json"));

            if (files == null) {
                out.println("[]");
                return;
            }

            List<Question> userQuestions = new ArrayList<>();
            for (File file : files) {
                try (FileReader reader = new FileReader(file)) {
                    Question q = GSON.fromJson(reader, Question.class);
                    if (q != null && q.username != null && q.username.equals(username)) {
                        userQuestions.add(q);
                    }
                }
            }

            userQuestions.sort(Comparator.comparing(Question::getTimestamp).reversed());

            out.println(GSON.toJson(userQuestions));

        } catch (Exception e) {
            out.println("error: Server error while getting user questions");
            e.printStackTrace();
        }
    }
    private static void handleVote(String cmd, String username, PrintWriter out, int voteValue) {
        int questionId = Integer.parseInt(cmd.split(":")[1]);
        File file = new File("questions/question_" + questionId + ".json");
        if (!file.exists()) {
            out.println("error");
            return;
        }

        try (FileReader reader = new FileReader(file)) {
            Question q = GSON.fromJson(reader, Question.class);
            boolean changed = q.vote(username, voteValue);

            try (FileWriter writer = new FileWriter(file)) {
                GSON.toJson(q, writer);
                out.println(changed ? "success" : "nochange");
            }
        } catch (Exception e) {
            out.println("error");
            e.printStackTrace();
        }
    }

    private static void handleVoteReply(String jsonPayload, PrintWriter out) {
        try {
            JsonObject request = GSON.fromJson(jsonPayload, JsonObject.class);

            if (!request.has("questionId") || !request.get("questionId").isJsonPrimitive()) {
                out.println("error: Missing or invalid 'questionId' in reply vote request.");
                return;
            }
            if (!request.has("replyAuthor") || !request.get("replyAuthor").isJsonPrimitive()) {
                out.println("error: Missing or invalid 'replyAuthor' in reply vote request.");
                return;
            }
            if (!request.has("replyTimestamp") || !request.get("replyTimestamp").isJsonPrimitive()) {
                out.println("error: Missing or invalid 'replyTimestamp' in reply vote request.");
                return;
            }
            if (!request.has("voterUsername") || !request.get("voterUsername").isJsonPrimitive()) {
                out.println("error: Missing or invalid 'voterUsername' in reply vote request.");
                return;
            }
            if (!request.has("voteValue") || !request.get("voteValue").isJsonPrimitive()) {
                out.println("error: Missing or invalid 'voteValue' in reply vote request.");
                return;
            }

            int questionId = request.get("questionId").getAsInt();
            String replyAuthor = request.get("replyAuthor").getAsString();
            String replyTimestampStr = request.get("replyTimestamp").getAsString();
            String voterUsername = request.get("voterUsername").getAsString();
            int voteValue = request.get("voteValue").getAsInt();

            File file = new File(QUESTIONS_DIR, "question_" + questionId + ".json");
            if (!file.exists()) {
                out.println("error: Question not found");
                return;
            }

            Question q;
            try (FileReader reader = new FileReader(file)) {
                q = GSON.fromJson(reader, Question.class);
                if (q == null) {
                    out.println("error: Failed to deserialize question.");
                    return;
                }
            }

            boolean foundAndChanged = false;
            for (Question.Reply reply : q.getReplies()) {
                if (reply.author != null && reply.author.equals(replyAuthor) &&
                        reply.timestamp != null && reply.timestamp.toString().equals(replyTimestampStr)) {

                    foundAndChanged = reply.vote(voterUsername, voteValue);
                    break;
                }
            }

            if (!foundAndChanged) {
                out.println("nochange");
                return;
            }

            try (FileWriter writer = new FileWriter(file)) {
                GSON.toJson(q, writer);
            }

            out.println("success");

        } catch (JsonSyntaxException e) {
            out.println("error: Invalid JSON format for reply vote request.");
        } catch (Exception e) {
            e.printStackTrace();
            out.println("error: Server error during reply vote.");
        }
    }
}