# TeamDesk

TeamDesk is a Java Swing desktop app for a small team. It has two parts: a task board to create and assign tasks, and a chat to talk in rooms or in private.

Built with Java, Swing, JDBC, and MySQL and chat socket as a classroom project.

![Board](docs/screenshots/board.png)

## Features

### Task board

- Four columns: To Do, In Progress, Review, Done
- Create a task, assign it to a teammate, and move it between columns with the `<` and `>` buttons
- Filter tasks by assignee, department, priority, or title, or show only your tasks
- A task page (double-click a card) that shows all the task's information: details, attachments, and the chat messages where it was shared

Each task has a title, description, status, priority (Low, Medium, High), due date, assignee, and department.

### Chat

- Department rooms: every user is added to the room of their department
- Public rooms: anyone can create one, and other users can browse and join
- Private chats between two users
- Messages can be text, an image, a file, or a link to a task
- Unread message count for each room

Images and files are saved in the database (max 10 MB). The chat uses a TCP socket for live updates; a 2-second refresh remains as a fallback.

### Private chat across users

The same private conversation is visible to both participants:

![Private chat for the first user](docs/screenshots/chat-private-user1.png)

![Private chat for the second user](docs/screenshots/chat-private-user2.png)

![Chat](docs/screenshots/chat.png)

## How to run

You need:

- Java 17 or newer
- Maven
- MySQL 8 

### 1. Create the database

From the project folder, run these two scripts. `schema.sql` deletes the `teamdesk` database if it already exists.

```bash
mysql -u root -p < database/schema.sql
```

```bash
mysql -u root -p < database/seed.sql
```

### 2. Set your database login

Copy `src/main/resources/db.properties.example` to `db.properties` in the project folder (next to `pom.xml`), then change the user and password:

```properties
db.url=jdbc:mysql://localhost:3306/teamdesk
db.user=root
db.password=your_password
chat.host=127.0.0.1
chat.port=5000
```

`chat.host` is the address of the first app's TCP server. Use `127.0.0.1` for
app windows on the same computer, or the server computer's IP address for
another computer on the network.

### 3. Build and start the app

```bash
mvn package
```

```bash
java -jar target/teamdesk.jar
```

Run the jar from the project folder so the app finds `db.properties`. In IntelliJ or Eclipse, you can also open the project as a Maven project and run `com.teamdesk.Main`.

### Demo users

Every demo user has the password `password`.

| Username | Name | Department |
|---|---|---|
| sara | Sara Amrani | Development |
| omar | Omar Benali | Development |
| youssef | Youssef Idrissi | Design |
| lina | Lina Tazi | Marketing |

You can also click **Create account** on the login screen.

## Database

| Table | Columns |
|---|---|
| department | id, name |
| app_user | id, username, full_name, password_hash, department_id |
| task | id, title, description, status, priority, due_date, assignee_id, department_id, created_by, created_at |
| attachment | id, file_name, content_type, size_bytes, data, uploaded_by, task_id |
| room | id, name, type, department_id, created_by |
| room_member | room_id, user_id, last_read_message_id |
| message | id, room_id, sender_id, type, body, attachment_id, task_id, sent_at |

Department rooms, public rooms, and private chats are all stored in the `room` table, with `type` set to `DEPARTMENT`, `PUBLIC`, or `PRIVATE`. Passwords are stored as a SHA-256 hash of `username:password`.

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

## Architecture

```text
Swing UI  ->  Services  ->  DAOs (JDBC)  ->  MySQL
```

- UI: the board, task forms, and chat screens. Database calls run in a `SwingWorker` (see `Async`).
- Services: validation and app logic (`AuthService`, `TaskService`, `ChatService`).
- DAOs: SQL queries with `PreparedStatement`.

## Project structure

```text
teamdesk/
├── pom.xml
├── database/
│   ├── schema.sql
│   └── seed.sql
├── docs/screenshots/
└── src/main/
    ├── resources/
    │   └── db.properties.example
    └── java/com/teamdesk/
        ├── Main.java
        ├── db/          DatabaseConnection
        ├── model/       User, Department, Task, TaskFilter, Attachment, Room, Message, enums
        ├── dao/         UserDao, DepartmentDao, TaskDao, AttachmentDao, RoomDao, MessageDao
        ├── service/     AuthService, TaskService, ChatService, FileReader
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
| Collections | Lists of tasks and messages, `groupingBy` to fill the board columns, a map of message rows in the chat |
| Exceptions | `ValidationException` for invalid input, error messages for database errors |
| JDBC | Prepared statements, transactions (new account, new room, file messages), files stored as BLOBs |
| Swing | Tabs, dialogs, file chooser, image previews |
| Multithreading | `SwingWorker` for database calls, `ScheduledExecutorService` to refresh the chat |

## Demo

1. Open two app windows and log in as `sara` and `omar`.
2. As Omar, create a task and assign it to Sara.
3. In `# development`, Omar clicks **Task** to share it. Sara clicks the card to open the task page.
4. Sara moves the task to In Progress and sends an image to Omar in a private chat.
5. Try to save a task with no title to show validation.
