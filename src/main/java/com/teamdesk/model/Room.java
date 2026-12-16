package com.teamdesk.model;

public class Room {

    private final int id;
    private final String name;
    private final RoomType type;
    private final int unreadCount;
    private final String otherUserName;

    /**
     * @param otherUserName for a private chat, the name of the other person; otherwise null
     */
    public Room(int id, String name, RoomType type, int unreadCount, String otherUserName) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.unreadCount = unreadCount;
        this.otherUserName = otherUserName;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public RoomType getType() {
        return type;
    }

    public int getUnreadCount() {
        return unreadCount;
    }

    /** "# general" for rooms, the other person's name for a private chat. */
    public String getDisplayName() {
        if (type == RoomType.PRIVATE) {
            return otherUserName == null ? "Private chat" : otherUserName;
        }
        return "# " + name;
    }

    @Override
    public String toString() {
        return getDisplayName();
    }
}
