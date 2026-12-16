package com.teamdesk.model;

/** The board columns, in order. */
public enum TaskStatus {
    TO_DO("To Do"),
    IN_PROGRESS("In Progress"),
    REVIEW("Review"),
    DONE("Done");

    private final String label;

    TaskStatus(String label) {
        this.label = label;
    }

    /** The column to the left, or null for the first column. */
    public TaskStatus previous() {
        return ordinal() == 0 ? null : values()[ordinal() - 1];
    }

    /** The column to the right, or null for the last column. */
    public TaskStatus next() {
        return ordinal() == values().length - 1 ? null : values()[ordinal() + 1];
    }

    @Override
    public String toString() {
        return label;
    }
}
