package com.example.nonprofit.dto;

import java.util.List;

/** Undo button state + command log for the "Action History" tab. */
public record ResourceCommandHistoryResponse(boolean canUndo, String undoDescription, List<Entry> entries) {

    /** action is EXECUTED or UNDONE; timestamp is ISO-8601. */
    public record Entry(long id, String action, String commandType, String description, String timestamp) { }
}
