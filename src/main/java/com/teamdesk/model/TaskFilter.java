package com.teamdesk.model;

/** The values chosen in the board's filter bar. A null value means "All". */
public class TaskFilter {

    private final Integer assigneeId;
    private final Integer departmentId;
    private final Priority priority;
    private final String search;
    private final boolean onlyMine;

    public TaskFilter(Integer assigneeId, Integer departmentId, Priority priority, String search, boolean onlyMine) {
        this.assigneeId = assigneeId;
        this.departmentId = departmentId;
        this.priority = priority;
        this.search = search == null ? "" : search.trim().toLowerCase();
        this.onlyMine = onlyMine;
    }

    public boolean matches(Task task, int currentUserId) {
        if (assigneeId != null && !assigneeId.equals(task.getAssigneeId())) {
            return false;
        }
        if (departmentId != null && departmentId != task.getDepartmentId()) {
            return false;
        }
        if (priority != null && priority != task.getPriority()) {
            return false;
        }
        if (onlyMine && !Integer.valueOf(currentUserId).equals(task.getAssigneeId())) {
            return false;
        }
        return search.isEmpty() || task.getTitle().toLowerCase().contains(search);
    }
}
