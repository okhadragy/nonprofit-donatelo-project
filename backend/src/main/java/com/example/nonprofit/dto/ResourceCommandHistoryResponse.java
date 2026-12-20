package com.example.nonprofit.dto;

import java.util.List;

/** Undo button state + command log for the "Action History" tab. */
public class ResourceCommandHistoryResponse {

    private final boolean canUndo;
    private final String undoDescription;
    private final List<ResourceCommandHistoryEntry> entries;

    public ResourceCommandHistoryResponse(
            boolean canUndo,
            String undoDescription,
            List<ResourceCommandHistoryEntry> entries) {
        this.canUndo = canUndo;
        this.undoDescription = undoDescription;
        this.entries = entries;
    }

    public boolean isCanUndo() {
        return canUndo;
    }

    public String getUndoDescription() {
        return undoDescription;
    }

    public List<ResourceCommandHistoryEntry> getEntries() {
        return entries;
    }
}
