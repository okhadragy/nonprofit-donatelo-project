package com.example.nonprofit.resource_command;

import com.example.nonprofit.models.resources.ResourceDistribution;


public class DistributeResourceCommand implements Command {

    private final ResourceInventory inventory; 
    private final Long resourceId, beneficiaryId;
    private final int quantity;  
    private final String description;
    private ResourceDistribution distribution; 

    public DistributeResourceCommand(ResourceInventory inventory, Long resourceId, Long beneficiaryId,
                                     int quantity, String description) {
        this.inventory = inventory;
        this.resourceId = resourceId;
        this.beneficiaryId = beneficiaryId;
        this.quantity = quantity;
        this.description = description;
    }

    @Override
    public void execute() {
        distribution = inventory.distribute(resourceId, beneficiaryId, quantity);
    }

    @Override
    public void undo() {
        inventory.cancelDistribution(distribution.getId());
    }

    public ResourceDistribution getDistribution() {
        return distribution;
    }

    @Override
    public String toString() {
        return description;
    }
}
