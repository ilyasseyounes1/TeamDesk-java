# SalesDesk

A Java Swing desktop app for managing accounts, contacts, opportunities, and campaigns, with employee chat powered by JDBC and MySQL.

SalesDesk is a classroom project for a small sales team. It demonstrates Java object-oriented programming, collections, exception handling, JDBC, Swing, and multithreading in a single Maven project.

## Features

| Module | What employees can do |
|---|---|
| Accounts | Add, view, edit, and delete company records. |
| Contacts | Manage people and link each contact to a company. |
| Opportunities | Track a deal's name, amount, company, and stage. Stages are New, In Progress, Won, and Lost. |
| Campaigns | Manage campaigns with start dates, end dates, and statuses. Optionally link deals to a campaign. |
| Chat | Send messages in a shared team room or in the room for a specific opportunity. |

For the classroom demo, each app window uses an employee selector. Two app instances connected to the same database can demonstrate a conversation.

## Application architecture

```mermaid
flowchart LR
    UI["Swing panels"] --> BG["Background tasks"]
    BG --> S["Opportunity and chat services"]
    BG --> D["JDBC DAOs"]
    S --> D
    D --> DB[("MySQL")]
```

- **Swing panels** display tables, forms, and chat messages. Accounts, contacts, and campaigns call their DAOs from background tasks.
- **Services** coordinate operations such as saving an opportunity and creating its chat room in one JDBC transaction.
- **DAOs** execute SQL with JDBC and map query results to Java objects.
- **MySQL** stores business records, employees, rooms, and messages.

## Data model

```mermaid
erDiagram
    ACCOUNT ||--o{ CONTACT : has
    ACCOUNT ||--o{ OPPORTUNITY : has
    CAMPAIGN o|--o{ OPPORTUNITY : groups
    OPPORTUNITY o|--|| CHAT_ROOM : links_to
    CHAT_ROOM ||--o{ MESSAGE : contains
    EMPLOYEE ||--o{ MESSAGE : sends
```

Each contact and opportunity belongs to one account. An opportunity may belong to one campaign and gets its own chat room. The shared team room has no linked opportunity. Each message stores its room, sender, text, and timestamp.

## Chat sequence

```mermaid
sequenceDiagram
    participant A as Employee A's app
    participant DB as MySQL
    participant B as Employee B's app
    A->>DB: Save message on a background thread
    B->>DB: Poll for messages in the open room
    DB-->>B: Return messages
    Note over B: Refresh the chat on the Swing event dispatch thread
```

Use a `SwingWorker` to send messages and a `ScheduledExecutorService` to refresh the open room every two seconds. For a small demo, reload the room's messages in ID order on each refresh. Update Swing components with `SwingUtilities.invokeLater()` and stop polling when the chat panel closes.

## File and folder structure

```text
salesdesk-java/
├── pom.xml                          # Maven and MySQL Connector/J dependency
├── README.md
├── database/
│   ├── schema.sql                   # Tables and relationships
│   └── seed.sql                     # Demo employees and team room
└── src/
    └── main/
        ├── java/
        │   └── com/
        │       └── salesdesk/
        │           ├── Main.java
        │           ├── db/
        │           │   └── DatabaseConnection.java
        │           ├── model/
        │           │   ├── Account.java
        │           │   ├── Contact.java
        │           │   ├── Opportunity.java
        │           │   ├── OpportunityStage.java
        │           │   ├── Campaign.java
        │           │   ├── Employee.java
        │           │   ├── ChatRoom.java
        │           │   └── Message.java
        │           ├── dao/
        │           │   ├── CrudDao.java
        │           │   ├── AccountDao.java
        │           │   ├── ContactDao.java
        │           │   ├── OpportunityDao.java
        │           │   ├── CampaignDao.java
        │           │   ├── EmployeeDao.java
        │           │   ├── ChatRoomDao.java
        │           │   └── MessageDao.java
        │           ├── service/
        │           │   ├── OpportunityService.java
        │           │   └── ChatService.java
        │           ├── exception/
        │           │   └── ValidationException.java
        │           └── ui/
        │               ├── MainFrame.java
        │               ├── AccountPanel.java
        │               ├── ContactPanel.java
        │               ├── OpportunityPanel.java
        │               ├── CampaignPanel.java
        │               ├── ChatPanel.java
        │               └── ChatRefreshTask.java
        └── resources/
            └── db.properties.example
```

## Java concepts demonstrated

| Concept | Example |
|---|---|
| OOP | Encapsulate fields in model classes and implement the generic `CrudDao<T>` interface in account and contact DAOs. |
| Collections | Display a `List<Contact>` in the contact table and a `List<Message>` in the chat panel. |
| Exceptions | Throw `ValidationException` for invalid input and display a readable error when a JDBC operation fails. |
| JDBC | Use `PreparedStatement`, try-with-resources, and a transaction for opportunity and room creation. |
| Swing | Use a `JTabbedPane` for navigation, `JTable` for records, and forms for add and edit operations. |
| Multithreading | Run database calls off the Swing event dispatch thread so the interface stays responsive. |

## Build order

1. Create the Maven project, MySQL schema, and JDBC connection.
2. Build the Accounts tab end to end. Reuse the pattern for Contacts and Campaigns.
3. Add Opportunities and create a chat room with each new deal.
4. Add the team room, message sending, and background refresh.

## Classroom demo

1. Open two app instances and select a different employee in each.
2. Create the **Atlas Services** account and add a contact.
3. Create a campaign, link the **Website Redesign** opportunity to it, and set the deal stage to **In Progress**.
4. Open the opportunity's chat room in both windows. Send a message and watch it appear in the second window.
5. Try to save an opportunity with an empty name to show validation and error handling.
