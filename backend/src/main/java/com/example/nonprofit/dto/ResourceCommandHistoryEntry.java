package com.example.nonprofit.dto;

/** Single executed or undone resource command entry; timestamp is ISO-8601. */
public class ResourceCommandHistoryEntry {

    private final long id;
    private final String action;
    private final String commandType;
    private final String description;
    private final String timestamp;

    public ResourceCommandHistoryEntry(
            long id,
            String action,
            String commandType,
            String description,
            String timestamp) {
        this.id = id;
        this.action = action;
        this.commandType = commandType;
        this.description = description;
        this.timestamp = timestamp;
    }

    public long getId() {
        return id;
    }

    public String getAction() {
        return action;
    }

    public String getCommandType() {
        return commandType;
    }

    public String getDescription() {
        return description;
    }

    public String getTimestamp() {
        return timestamp;
    }
}
