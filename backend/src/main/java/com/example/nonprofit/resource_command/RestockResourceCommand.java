package com.example.nonprofit.resource_command;

//add units to stock; undo() removes the same amount. 
public class RestockResourceCommand implements Command {

    private final ResourceInventory inventory;
    private final Long resourceId;
    private final int quantity;
    private final String description;

    public RestockResourceCommand(ResourceInventory inventory, Long resourceId, int quantity, String description) {
        this.inventory = inventory;
        this.resourceId = resourceId;
        this.quantity = quantity;
        this.description = description;
    }

    @Override public void execute() { inventory.changeStock(resourceId, quantity); }
    @Override public void undo() { inventory.changeStock(resourceId, -quantity); }
    @Override public String toString() { return description; }
}
