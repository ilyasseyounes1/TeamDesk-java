package com.teamdesk.model;

public class User {

    private final int id;
    private final String username;
    private final String fullName;
    private final int departmentId;
    private final String departmentName;

    public User(int id, String username, String fullName, int departmentId, String departmentName) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.departmentId = departmentId;
        this.departmentName = departmentName;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public int getDepartmentId() {
        return departmentId;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    @Override
    public String toString() {
        return fullName;
    }
}
