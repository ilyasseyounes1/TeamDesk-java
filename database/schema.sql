-- TeamDesk database
-- Warning: this deletes the teamdesk database if it already exists.

DROP DATABASE IF EXISTS teamdesk;
CREATE DATABASE teamdesk CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE teamdesk;

CREATE TABLE department (
    id   INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE app_user (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(30) NOT NULL UNIQUE,
    full_name     VARCHAR(80) NOT NULL,
    password_hash CHAR(64)    NOT NULL,
    department_id INT         NOT NULL,
    FOREIGN KEY (department_id) REFERENCES department (id)
);

CREATE TABLE task (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    title         VARCHAR(150) NOT NULL,
    description   TEXT,
    status        ENUM ('TO_DO', 'IN_PROGRESS', 'REVIEW', 'DONE') NOT NULL DEFAULT 'TO_DO',
    priority      ENUM ('LOW', 'MEDIUM', 'HIGH') NOT NULL DEFAULT 'MEDIUM',
    due_date      DATE NULL,
    assignee_id   INT  NULL,
    department_id INT  NOT NULL,
    created_by    INT  NOT NULL,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (assignee_id) REFERENCES app_user (id) ON DELETE SET NULL,
    FOREIGN KEY (department_id) REFERENCES department (id),
    FOREIGN KEY (created_by) REFERENCES app_user (id)
);

-- Files and images. task_id is set for task attachments and NULL for chat files.
CREATE TABLE attachment (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    file_name    VARCHAR(255) NOT NULL,
    content_type VARCHAR(100),
    size_bytes   INT      NOT NULL,
    data         LONGBLOB NOT NULL,
    uploaded_by  INT      NOT NULL,
    task_id      INT      NULL,
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (uploaded_by) REFERENCES app_user (id),
    FOREIGN KEY (task_id) REFERENCES task (id) ON DELETE CASCADE
);

CREATE TABLE room (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(60) NOT NULL,
    type          ENUM ('DEPARTMENT', 'PUBLIC', 'PRIVATE') NOT NULL,
    department_id INT NULL,
    created_by    INT NULL,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (department_id) REFERENCES department (id),
    FOREIGN KEY (created_by) REFERENCES app_user (id) ON DELETE SET NULL
);

CREATE TABLE room_member (
    room_id              INT NOT NULL,
    user_id              INT NOT NULL,
    last_read_message_id INT NOT NULL DEFAULT 0,
    PRIMARY KEY (room_id, user_id),
    FOREIGN KEY (room_id) REFERENCES room (id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE
);

CREATE TABLE message (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    room_id       INT NOT NULL,
    sender_id     INT NOT NULL,
    type          ENUM ('TEXT', 'IMAGE', 'FILE', 'TASK') NOT NULL,
    body          TEXT,
    attachment_id INT NULL,
    task_id       INT NULL,
    sent_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (room_id) REFERENCES room (id) ON DELETE CASCADE,
    FOREIGN KEY (sender_id) REFERENCES app_user (id),
    FOREIGN KEY (attachment_id) REFERENCES attachment (id) ON DELETE SET NULL,
    FOREIGN KEY (task_id) REFERENCES task (id) ON DELETE SET NULL,
    INDEX idx_message_room (room_id, id)
);
