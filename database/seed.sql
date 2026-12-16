-- Demo data. Every user's password is: password
USE teamdesk;

INSERT INTO department (id, name) VALUES
    (1, 'Development'),
    (2, 'Design'),
    (3, 'Marketing');

-- The password hash is SHA-256 of "username:password", the same as AuthService.
INSERT INTO app_user (id, username, full_name, password_hash, department_id) VALUES
    (1, 'sara',    'Sara Amrani',     SHA2(CONCAT('sara', ':', 'password'), 256),    1),
    (2, 'omar',    'Omar Benali',     SHA2(CONCAT('omar', ':', 'password'), 256),    1),
    (3, 'youssef', 'Youssef Idrissi', SHA2(CONCAT('youssef', ':', 'password'), 256), 2),
    (4, 'lina',    'Lina Tazi',       SHA2(CONCAT('lina', ':', 'password'), 256),    3);

-- One room per department, plus two public rooms
INSERT INTO room (id, name, type, department_id, created_by) VALUES
    (1, 'development', 'DEPARTMENT', 1, NULL),
    (2, 'design',      'DEPARTMENT', 2, NULL),
    (3, 'marketing',   'DEPARTMENT', 3, NULL),
    (4, 'general',     'PUBLIC',     NULL, 1),
    (5, 'java-help',   'PUBLIC',     NULL, 2);

INSERT INTO room_member (room_id, user_id) VALUES
    (1, 1), (1, 2),
    (2, 3),
    (3, 4),
    (4, 1), (4, 2), (4, 3), (4, 4),
    (5, 2);

INSERT INTO task (id, title, description, status, priority, due_date, assignee_id, department_id, created_by) VALUES
    (1, 'Project setup', 'Create the Maven project and the database.', 'DONE', 'MEDIUM', '2026-12-10', 2, 1, 1),
    (2, 'Seed data', 'Add demo users, rooms, and tasks.', 'DONE', 'LOW', '2026-12-12', 1, 1, 2),
    (3, 'App logo', 'Design a simple logo for the login screen.', 'REVIEW', 'LOW', '2026-12-18', 3, 2, 1),
    (4, 'Navigation bar', 'Add the Board and Chat tabs.', 'IN_PROGRESS', 'MEDIUM', '2026-12-22', 2, 1, 1),
    (5, 'Database schema', 'Write all tables with foreign keys.', 'IN_PROGRESS', 'HIGH', '2026-12-17', 1, 1, 2),
    (6, 'Login screen', 'Build the login form with username and password fields. Show an error message when the login fails.', 'TO_DO', 'HIGH', '2026-12-20', 1, 1, 2),
    (7, 'Password reset', 'Let a user change their password.', 'TO_DO', 'MEDIUM', '2026-12-23', 2, 1, 1),
    (8, 'Launch post', 'Write a post to announce the app.', 'TO_DO', 'LOW', NULL, 4, 3, 4);

INSERT INTO message (room_id, sender_id, type, body, task_id) VALUES
    (1, 2, 'TEXT', 'Hi Sara, can you take this one?', NULL),
    (1, 2, 'TASK', NULL, 6),
    (1, 1, 'TEXT', 'Sure, I will start today.', NULL),
    (4, 4, 'TEXT', 'Welcome to TeamDesk everyone!', NULL),
    (4, 3, 'TEXT', 'The new logo is ready for review.', NULL);
