# Curion

A JavaFX desktop Q&A, social networking, and direct-messaging application backed by a multi-threaded TCP socket server with JSON file persistence.

Users can sign up, ask and edit questions, post and vote on replies, inspect profile statistics, send/manage friend requests, and exchange direct messages in real time over sockets.

## Features

- **Authentication & Profiles** — Login, signup, session management, user search, profile stats (questions/replies counts), and personal question/reply history.
- **Q&A Feed** — Post questions, update questions, add replies, and upvote/downvote both questions and replies.
- **Friends System** — Search users, send friend requests, accept or reject incoming requests, view friends, and remove friends.
- **Direct Messaging** — One-to-one chat window with friends backed by persisted message history.
- **Client–Server Architecture** — Line-delimited TCP socket protocol with JSON payloads (`Gson`), multi-threaded server handling one thread per client connection, and local JSON storage.

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Desktop UI** | Java 21, JavaFX 21 (Controls, FXML), custom CSS stylesheets |
| **Networking** | Java TCP `ServerSocket` / `Socket` (port `50000`) |
| **Serialization & Storage** | Gson `2.10.1` with custom `LocalDateTimeAdapter`, JSON files (`users/`, `questions/`, `friend_requests/`, `messages/`) |
| **Build Tool** | Maven (with included Maven Wrapper `mvnw` / `mvnw.cmd`) |

## Project Structure

```text
Curion/
├── demo1/
│   ├── pom.xml                                    # Maven configuration (Java 21, JavaFX 21, Gson)
│   ├── mvnw / mvnw.cmd                            # Maven Wrapper scripts
│   └── src/
│       ├── image/Curion.png                       # Application branding asset
│       └── main/
│           ├── java/
│           │   ├── module-info.java
│           │   └── com/example/demo1/
│           │       ├── Main.java                  # JavaFX entry point (loads login.fxml)
│           │       ├── Login.java / Signup.java   # Auth controllers
│           │       ├── AfterLogin.java            # Main Q&A feed controller
│           │       ├── AskAQuestion.java          # Question posting controller
│           │       ├── Profile.java               # Profile & stats controller
│           │       ├── ChatWindow.java            # Direct messaging controller
│           │       ├── FriendRequest.java         # Friend request model/helper
│           │       ├── Session.java               # Active client session state
│           │       ├── model/                     # Answer, ChatMessage, Question, User, LocalDateTimeAdapter
│           │       └── network/
│           │           ├── Server.java            # Multi-threaded TCP server (port 50000)
│           │           └── Client.java            # Socket client helper (10s timeout)
│           └── resources/com/example/demo1/
│               ├── fxml_files/                    # Active FXML views
│               ├── style_files/                   # CSS themes for each screen
│               ├── fonts/                         # JetBrainsMonoNL-Regular.ttf
│               └── old_files/                     # Archived earlier FXML/CSS revisions
├── users/users.json                               # Persisted user records
├── questions/                                     # Persisted question/reply JSON files
├── friend_requests/                               # Persisted friend request JSON files
└── messages/                                      # Persisted chat history JSON files
```

## TCP Server Protocol

Each request opens a TCP connection to port `50000`, sends a command line followed by an optional JSON payload and a blank line, and receives a blank-line-terminated response:

- **Auth:** `LOGIN`, `SIGNUP`
- **Questions & Replies:** `GET_QUESTIONS`, `POST_QUESTION`, `UPDATE_QUESTION`, `ADD_REPLY`, `UPVOTE_QUESTION`, `DOWNVOTE_QUESTION`, `VOTE_REPLY`
- **Users & Stats:** `FIND_USER`, `GET_USER_STATS`, `GET_USER_QUESTIONS`, `GET_USER_REPLIES`
- **Friends:** `GET_FRIENDS`, `SEND_FRIEND_REQUEST`, `GET_FRIEND_REQUESTS`, `ACCEPT_REQUEST`, `REJECT_REQUEST`, `REMOVE_FRIEND`
- **Messaging:** `SEND_MESSAGE`, `GET_MESSAGES_WITH`

## How to Run

### Prerequisites

- **JDK 21**
- **Maven** (or use `./mvnw` / `mvnw.cmd` inside `demo1/`)

### 1. Start the server

Run `com.example.demo1.network.Server` from the **repository root** so it reads/writes `users/`, `questions/`, `friend_requests/`, and `messages/` in place (e.g., via IntelliJ IDEA or Maven after compiling inside `demo1/`):

```bash
cd demo1
./mvnw compile
```

Then run `com.example.demo1.network.Server` from the repo root directory. It listens on port **`50000`**.

### 2. Configure server IP on the client

In `demo1/src/main/java/com/example/demo1/network/Client.java`, `SERVER_IP` is currently set to a LAN address (`192.168.1.189`). Change it to `"127.0.0.1"` when running server and client on the same machine.

### 3. Launch the JavaFX client

Run `com.example.demo1.Main` (either from IntelliJ IDEA or with JavaFX 21 on the module path).

> Note: `demo1/pom.xml` currently lists `com.example.demo1.HelloApplication` in the `javafx-maven-plugin` configuration; update `<mainClass>` to `com.example.demo1/com.example.demo1.Main` if launching via `./mvnw javafx:run`.
