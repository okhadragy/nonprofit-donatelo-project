package com.example.nonprofit.resource_command;

import java.util.Arrays;


public class MacroCommand implements Command {

    private final Command[] commands;

    public MacroCommand(Command[] commands) {
        this.commands = commands;
    }

    @Override
    public void execute() {
        for (Command command : commands) command.execute();
    }

    @Override
    public void undo() {
        for (int i = commands.length - 1; i >= 0; i--) commands[i].undo();
    }

    @Override
    public String toString() {
        return "Macro " + Arrays.toString(commands);
    }
}
