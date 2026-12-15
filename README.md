# TeamDesk

TeamDesk is a Java Swing desktop app for a small team. It has two parts: a task board to create and assign tasks, and a chat to talk in rooms or in private.

Built with Java, Swing, JDBC, and MySQL as a classroom project.

## Features

### Task board

- Four columns: To Do, In Progress, Review, Done
- Create a task, assign it to a teammate, and move it between columns
- Filter tasks by assignee, department, priority, or title, or show only your tasks
- A task page that shows all the task's information: details, attachments, and the chat messages where it was shared

Each task has a title, description, status, priority (Low, Medium, High), due date, assignee, and department.

### Chat

- Department rooms: every user is added to the room of their department
- Public rooms: anyone can create one, and other users can browse and join
- Private chats between two users
- Messages can be text, an image, a file, or a link to a task
- Unread message count for each room

Images and files are saved in the database (max 10 MB). The chat checks for new messages every 2 seconds.

## Database

| Table | Columns |
|---|---|
| department | id, name |
| app_user | id, username, full_name, password_hash, department_id |
| task | id, title, description, status, priority, due_date, assignee_id, department_id, created_by, created_at |
| attachment | id, file_name, content_type, size_bytes, data, uploaded_by, task_id |
| room | id, name, type, department_id |
| room_member | room_id, user_id, last_read_message_id |
| message | id, room_id, sender_id, type, body, attachment_id, task_id, sent_at |

Department rooms, public rooms, and private chats are all stored in the `room` table, with `type` set to `DEPARTMENT`, `PUBLIC`, or `PRIVATE`.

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

- UI: the board, task forms, and chat screens. Database calls run in a `SwingWorker`.
- Services: validation and app logic (`AuthService`, `TaskService`, `ChatService`).
- DAOs: SQL queries with `PreparedStatement`.

## Project structure

```text
teamdesk/
├── pom.xml
├── database/
│   ├── schema.sql
│   └── seed.sql
└── src/main/
    ├── resources/
    │   └── db.properties.example
    └── java/com/teamdesk/
        ├── Main.java
        ├── db/          DatabaseConnection
        ├── model/       User, Department, Task, Attachment, Room, Message, enums
        ├── dao/         UserDao, DepartmentDao, TaskDao, AttachmentDao, RoomDao, MessageDao
        ├── service/     AuthService, TaskService, ChatService
        ├── exception/   ValidationException
        └── ui/
            ├── LoginFrame, MainFrame
            ├── board/   BoardPanel, FilterBar, ColumnPanel, TaskCard, TaskFormDialog, TaskDetailsDialog
            └── chat/    ChatPanel, RoomSidebar, MessageListPanel, MessageInputBar, BrowseRoomsDialog
```

## Java concepts used

| Concept | Where |
|---|---|
| OOP | Model classes, enums for status, priority, room type, and message type |
| Collections | Lists of tasks and messages, a map of tasks by status for the columns |
| Exceptions | `ValidationException` for invalid input, error messages for database errors |
| JDBC | Prepared statements, transactions, storing files as BLOBs |
| Swing | Tabs, dialogs, file chooser, image previews |
| Multithreading | `SwingWorker` for database calls, `ScheduledExecutorService` to refresh the chat |

## Roadmap

1. Project setup: Maven, database schema, login, main window
2. Board: columns, task cards, create and edit tasks
3. Filters, task page, and task attachments
4. Chat: department rooms and text messages
5. Public rooms, private chats, unread counts
6. Images, files, and sharing tasks in chat

## Demo

1. Open two app windows and log in as two different users.
2. Create a task and assign it to the other user.
3. Share the task in the department room. The other user opens it from the chat.
4. Move the task to In Progress and send an image in a private chat.
5. Try to save a task with no title to show validation.
