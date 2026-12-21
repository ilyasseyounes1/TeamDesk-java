# TeamDesk

TeamDesk is a Java desktop app for a small team. It puts two tools in one window:

- a **task board** to create, assign, and follow tasks
- a **team chat** with rooms and private messages, updated live with TCP sockets

Classroom project by Ilyasse Younes and Ilyass Ourahou.

![Board](docs/screenshots/board.png)

## Contents

1. [Tech stack](#tech-stack)
2. [Features](#features)
3. [Architecture](#architecture)
4. [Live chat with sockets](#live-chat-with-sockets)
5. [Database](#database)
6. [How to run](#how-to-run)
7. [Project structure](#project-structure)
8. [Java concepts used](#java-concepts-used)
9. [Demo](#demo)

## Tech stack

| Part | Tool |
|---|---|
| Language | Java 17 |
| Build | Maven |
| Interface | Swing + FlatLaf |
| Database | MySQL 8, accessed with JDBC |
| Live updates | TCP sockets (`ServerSocket` / `Socket`) |

## Features

### Task board

```mermaid
stateDiagram-v2
    direction LR
    [*] --> ToDo
    ToDo --> InProgress
    InProgress --> Review
    Review --> Done
    Done --> [*]
```

- Four columns: To Do, In Progress, Review, Done
- Create a task, assign it to a teammate, and move it between columns with the `<` and `>` buttons
- Filter by assignee, department, priority, or title, or show only your tasks
- Double-click a card to open the task page: details, attachments, and the chat messages where the task was shared

Each task has a title, description, status, priority (Low, Medium, High), due date, assignee, and department.

### Chat

| Room type | Who is in it |
|---|---|
| Department | Every user of the department, added automatically |
| Public | Anyone can create one; other users browse and join |
| Private | Two users |

- Messages can be text, an image, a file, or a link to a task
- Unread message count for each room
- Images and files are saved in the database (max 10 MB)

![Chat](docs/screenshots/chat.png)

The same private conversation, seen by both users:

| First user | Second user |
|---|---|
| ![Private chat for the first user](docs/screenshots/chat-private-user1.png) | ![Private chat for the second user](docs/screenshots/chat-private-user2.png) |

## Architecture

The code is split in layers. Each layer only talks to the one below it.

```mermaid
flowchart LR
    UI["UI<br/>Swing screens"] --> S["Services<br/>rules and validation"]
    S --> D["DAOs<br/>SQL with JDBC"]
    D --> DB[("MySQL")]
    UI <--> H["ChatSocketHub<br/>TCP events"]
```

| Layer | Classes | Role |
|---|---|---|
| UI | `LoginFrame`, `MainFrame`, `board/*`, `chat/*` | Screens. Database calls run in the background with `SwingWorker` (`Async`) |
| Services | `AuthService`, `TaskService`, `ChatService` | Validation and app logic |
| DAOs | `UserDao`, `TaskDao`, `RoomDao`, `MessageDao`, ... | SQL queries with `PreparedStatement` |
| Socket | `ChatSocketHub` | Tells the other open apps that a room has new messages |

## Live chat with sockets

Messages are always saved in MySQL. The socket does not carry the messages: it only sends a short event so the other apps know they should reload a room.

### Who is the server

The first app that starts opens the server. The next apps connect to it.

```mermaid
flowchart TD
    A[App starts] --> B{Port chat.port free?}
    B -- yes --> C[Open ServerSocket<br/>this app is the server]
    B -- no --> D[Connect to chat.host:chat.port<br/>this app is a client]
    D -- connection fails --> E[No socket<br/>2-second refresh only]
```

### Sending a message

```mermaid
sequenceDiagram
    participant A as App A (sender)
    participant DB as MySQL
    participant S as Socket server
    participant B as App B

    A->>DB: INSERT message
    A->>S: MESSAGE 3
    S->>B: MESSAGE 3
    B->>DB: SELECT new messages of room 3
    DB-->>B: new rows
    Note over B: the message appears right away
```

### Events

| Event | Sent when | What the other apps do |
|---|---|---|
| `MESSAGE <roomId>` | A text, image, file, or task is sent | Reload the open room and the unread counts |
| `ROOMS` | A new private chat is opened | Reload the room list |

If the socket is not available, a timer still checks for new messages every 2 seconds, so the chat keeps working.

## Database

7 tables. Rooms of all types are stored in the same `room` table, with `type` set to `DEPARTMENT`, `PUBLIC`, or `PRIVATE`.

```mermaid
erDiagram
    DEPARTMENT ||--o{ APP_USER : has
    DEPARTMENT ||--o{ TASK : has
    APP_USER ||--o{ TASK : assigned
    TASK ||--o{ ATTACHMENT : has
    ROOM ||--o{ ROOM_MEMBER : has
    APP_USER ||--o{ ROOM_MEMBER : joins
    ROOM ||--o{ MESSAGE : contains
    APP_USER ||--o{ MESSAGE : sends
```

| Table | Columns |
|---|---|
| department | id, name |
| app_user | id, username, full_name, password_hash, department_id |
| task | id, title, description, status, priority, due_date, assignee_id, department_id, created_by, created_at |
| attachment | id, file_name, content_type, size_bytes, data, uploaded_by, task_id |
| room | id, name, type, department_id, created_by |
| room_member | room_id, user_id, last_read_message_id |
| message | id, room_id, sender_id, type, body, attachment_id, task_id, sent_at |

Passwords are stored as a SHA-256 hash of `username:password`.

## How to run

You need Java 17 or newer, Maven, and MySQL 8.

### 1. Create the database

From the project folder. `schema.sql` deletes the `teamdesk` database if it already exists.

```bash
mysql -u root -p < database/schema.sql
```

```bash
mysql -u root -p < database/seed.sql
```

### 2. Settings

Copy `src/main/resources/db.properties.example` to `db.properties` in the project folder (next to `pom.xml`) and set your password:

```properties
db.url=jdbc:mysql://localhost:3306/teamdesk
db.user=root
db.password=your_password
chat.host=127.0.0.1
chat.port=5000
```

| Setting | Meaning |
|---|---|
| `db.url`, `db.user`, `db.password` | MySQL connection |
| `chat.port` | Port of the chat socket server |
| `chat.host` | Address a client app connects to when the port is already taken. `127.0.0.1` for windows on the same computer |

### 3. Build and start

```bash
mvn package
```

```bash
java -jar target/teamdesk.jar
```

Run the jar from the project folder so the app finds `db.properties`. In IntelliJ or Eclipse, open the project as a Maven project and run `com.teamdesk.Main`.

To try the live chat, start the app twice and log in with two different users.

### Demo users

All demo users have the password `password`. You can also click **Create account** on the login screen.

| Username | Name | Department |
|---|---|---|
| sara | Sara Amrani | Development |
| omar | Omar Benali | Development |
| youssef | Youssef Idrissi | Design |
| lina | Lina Tazi | Marketing |

## Project structure

```text
teamdesk/
├── pom.xml
├── database/        schema.sql, seed.sql
├── docs/screenshots/
└── src/main/
    ├── resources/   db.properties.example
    └── java/com/teamdesk/
        ├── Main.java
        ├── db/          DatabaseConnection
        ├── model/       User, Department, Task, TaskFilter, Attachment, Room, Message, enums
        ├── dao/         UserDao, DepartmentDao, TaskDao, AttachmentDao, RoomDao, MessageDao
        ├── service/     AuthService, TaskService, ChatService, FileReader
        ├── socket/      ChatSocketHub
        ├── exception/   ValidationException
        └── ui/
            ├── LoginFrame, RegisterDialog, MainFrame, Async, Ui
            ├── board/   BoardPanel, FilterBar, ColumnPanel, TaskCard,
            │            TaskFormPanel, TaskFormDialog, TaskDetailsDialog
            └── chat/    ChatPanel, RoomSidebar, MessageListPanel, MessageInputBar,
                         BrowseRoomsDialog, ChatRefreshTask
```

## Java concepts used

| Concept | Where |
|---|---|
| OOP | Model classes, enums for status, priority, room type, and message type |
| Collections | Lists of tasks and messages, `groupingBy` to fill the board columns, `CopyOnWriteArrayList` for socket clients |
| Exceptions | `ValidationException` for invalid input, error messages for database errors |
| JDBC | Prepared statements, transactions (new account, new room, file messages), files stored as BLOBs |
| Swing | Tabs, dialogs, file chooser, image previews |
| Multithreading | `SwingWorker` for database calls, `ScheduledExecutorService` for the refresh, one thread per socket connection |
| Networking | `ServerSocket` and `Socket` to send chat events between apps |

## Demo

1. Start the app twice and log in as `sara` and `omar`.
2. As Omar, create a task and assign it to Sara.
3. In `# development`, Omar clicks **Task** to share it. Sara sees it right away and clicks the card to open the task page.
4. Sara moves the task to In Progress and sends an image to Omar in a private chat.
5. Try to save a task with no title to show validation.
