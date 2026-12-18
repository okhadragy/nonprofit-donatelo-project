package com.example.nonprofit.resource_command;

// the invoker starts with it, so nothing is ever null. 
public class NoCommand implements Command {
    @Override public void execute() { }
    @Override public void undo() { }
    @Override public String toString() { return "No command"; }
}
