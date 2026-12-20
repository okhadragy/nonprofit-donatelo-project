package com.example.nonprofit.resource_command;

import com.example.nonprofit.dto.ResourceCommandHistoryEntry;
import com.example.nonprofit.dto.ResourceCommandHistoryResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedList;

import static org.springframework.http.HttpStatus.BAD_REQUEST;


@Component
public class ResourceCommandInvoker {

    private final Command noCommand = new NoCommand();
    private Command command = noCommand;     
    private Command undoCommand = noCommand; 
    private final LinkedList<ResourceCommandHistoryEntry> log = new LinkedList<>();
    private long nextId = 1;

    public synchronized void setCommand(Command command) {
        this.command = command;
    }

    public synchronized void pressButton() {
        command.execute();     
        undoCommand = command;
        record("EXECUTED", command);
        command = noCommand;
    }

    public synchronized void undoButtonWasPushed() {
        if (undoCommand == noCommand) throw new ResponseStatusException(BAD_REQUEST, "Nothing to undo");
        undoCommand.undo();
        record("UNDONE", undoCommand);
        undoCommand = noCommand;
    }

    public synchronized ResourceCommandHistoryResponse getHistory() {
        boolean canUndo = undoCommand != noCommand;
        return new ResourceCommandHistoryResponse(canUndo, canUndo ? undoCommand.toString() : null, new ArrayList<>(log));
    }

    private void record(String action, Command cmd) {
        System.out.println("[ResourceCommandInvoker] " + action + ": " + cmd);
        log.addFirst(new ResourceCommandHistoryEntry(nextId++, action, cmd.getClass().getSimpleName(), cmd.toString(), Instant.now().toString()));
        if (log.size() > 50) log.removeLast();
    }
}
