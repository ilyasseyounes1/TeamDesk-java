# Contributing to SalesDesk

Set up Maven, MySQL, and the main Swing window together. Then build the features in this order.

| Step | Ilyasse Younes | Ilyass Ourahou |
|---|---|---|
| 1 | Accounts | Campaigns |
| 2 | Opportunities | Contacts |
| 3 | Chat refresh with `ScheduledExecutorService` | Chat sending with `SwingWorker` |

Build each feature from start to finish. Write the MySQL table, Java model, JDBC queries, Swing screen, and input validation. Use `SwingWorker` for database calls from your screens. Merge Accounts and Campaigns before linking them to the other features.

For chat, switch roles after the first version works. Each person makes a small change to the other's code. Test the team room and an opportunity room together using two app windows.

## Working on GitHub

1. Create a branch for each feature, such as `feature/accounts`.
2. Open a pull request with a short description and steps to test it.
3. Ask your teammate to try it, then merge and pull the latest `main`.
