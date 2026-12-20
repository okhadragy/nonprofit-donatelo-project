package com.example.nonprofit.resource_command;

import com.example.nonprofit.models.resources.ResourceDistribution;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class ResourceCommandPatternTest {

    private ResourceInventory inventory; // receiver (mocked)
    private ResourceCommandInvoker invoker;

    @BeforeEach
    void setUp() {
        inventory = mock(ResourceInventory.class);
        invoker = new ResourceCommandInvoker();
    }

    private void run(Command command) {
        invoker.setCommand(command);
        invoker.pressButton();
    }

    private RestockResourceCommand restock(long id, int qty) {
        return new RestockResourceCommand(inventory, id, qty, "Restock " + qty + " x R" + id);
    }

    @Test
    void invokerStartsWithNoCommand_soNothingToUndo() {
        assertFalse(invoker.getHistory().isCanUndo());
        assertThrows(ResponseStatusException.class, () -> invoker.undoButtonWasPushed());
        invoker.pressButton(); // NoCommand: does nothing
        verifyNoInteractions(inventory);
    }

    @Test
    void distributeCommand_delegatesToReceiver_andUndoCancelsThatDistribution() {
        ResourceDistribution created = mock(ResourceDistribution.class);
        when(created.getId()).thenReturn(77L);
        when(inventory.distribute(1L, 2L, 5)).thenReturn(created);

        DistributeResourceCommand command = new DistributeResourceCommand(inventory, 1L, 2L, 5, "Distribute 5 x Food Box to Sara");
        run(command);
        verify(inventory).distribute(1L, 2L, 5);
        assertSame(created, command.getDistribution());
        assertEquals("Distribute 5 x Food Box to Sara", invoker.getHistory().getUndoDescription());

        invoker.undoButtonWasPushed();
        verify(inventory).cancelDistribution(77L);
        assertFalse(invoker.getHistory().isCanUndo(), "same command must not be undone twice");
    }

    @Test
    void restockCommand_undoMirrorsExecute() {
        run(restock(3L, 10));
        verify(inventory).changeStock(3L, 10);
        invoker.undoButtonWasPushed();
        verify(inventory).changeStock(3L, -10);
    }

    @Test
    void undoReversesOnlyTheMostRecentCommand() {
        run(restock(1L, 4));
        run(restock(2L, 6));
        invoker.undoButtonWasPushed();
        verify(inventory).changeStock(2L, -6);
        verify(inventory, never()).changeStock(1L, -4);
    }

    @Test
    void failedExecute_keepsPreviousUndoCommand() {
        run(restock(1L, 4));
        when(inventory.distribute(1L, 2L, 99)).thenThrow(new IllegalStateException("Not enough stock"));
        assertThrows(IllegalStateException.class, () -> run(new DistributeResourceCommand(inventory, 1L, 2L, 99, "too many")));
        assertEquals("Restock 4 x R1", invoker.getHistory().getUndoDescription());
        assertEquals(1, invoker.getHistory().getEntries().size());
    }

    @Test
    void macroCommand_executesAll_andUndoesInReverseOrder() {
        run(new MacroCommand(new Command[]{restock(1L, 10), restock(2L, 10)}));
        verify(inventory).changeStock(1L, 10);
        verify(inventory).changeStock(2L, 10);

        invoker.undoButtonWasPushed();
        InOrder order = inOrder(inventory);
        order.verify(inventory).changeStock(2L, -10);
        order.verify(inventory).changeStock(1L, -10);
    }

    @Test
    void logRecordsExecutedAndUndoneNewestFirst() {
        run(restock(1L, 4));
        invoker.undoButtonWasPushed();
        var entries = invoker.getHistory().getEntries();
        assertEquals(2, entries.size());
        assertEquals("UNDONE", entries.get(0).getAction());
        assertEquals("EXECUTED", entries.get(1).getAction());
        assertEquals("RestockResourceCommand", entries.get(1).getCommandType());
    }
}
