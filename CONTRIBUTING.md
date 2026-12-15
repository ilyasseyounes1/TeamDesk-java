# Contributing to TeamDesk

Build phase 1 together: the Maven project, the MySQL schema, the database connection, the login screen, and the main window with its two tabs. Then split the work. One person builds the board and the other builds the chat.

| Step | Ilyasse Younes (Board) | Ilyass Ourahou (Chat) |
|---|---|---|
| 1 | Columns, task cards, and moving tasks | Room sidebar and department rooms |
| 2 | Task form for create and edit | Text messages and the 2-second refresh |
| 3 | Filter bar | Public rooms and private chats |
| 4 | Task details page and attachments | Image, file, and task messages |

Build each feature from start to finish: the MySQL table, the Java model, the DAO, the service, the Swing screen, and input validation. Use a `SwingWorker` for every database call made from a screen.

Two features connect the parts. Do them together at the end:

- **Share a task in chat.** The chat needs `TaskDao` and `TaskDetailsDialog` from the board.
- **Shared in chat on the details page.** The board needs `MessageDao` from the chat.

## Working on GitHub

1. Create a branch for each feature, such as `feature/board-columns` or `feature/chat-rooms`.
2. Open a pull request with a short description and steps to test it.
3. Ask your teammate to try it, then merge and pull the latest `main`.
