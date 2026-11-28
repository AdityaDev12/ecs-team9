package Harness;

import Protocol.DoorProtocol;
import SoftwareBus.Message;
import SoftwareBus.Topics;
import SoftwareBus.SoftwareBus;
import java.util.UUID;

/**
 * CHANGE BOOLEAN IN MAIN TO DEACTIVATE THIS TEST!!!
 *
 * simulates commands sent by the Elevator Controller to test the
 * Door subsystem. Test publishes OPEN and CLOSE commands through
 * Software Bus for specified elevator.
 */

public class DoorCommandTest {
    private static final int COMMAND_DELAY_MS = 4000;
    private final SoftwareBus bus;
    private final UUID testId;
    private final int elevator;

    public DoorCommandTest(SoftwareBus bus, int elevator) {
        if (bus == null) {
            throw new IllegalArgumentException(
                    "[DoorTest]: SoftwareBus cannot be null"
            );
        }
        if (elevator < 1 || elevator > 4) {
            throw new IllegalArgumentException(
                    "[DoorTest]: Invalid elevator number"
            );
        }
        this.bus = bus;
        this.elevator = elevator;
        this.testId = bus.register();
    }

    public void start() {
        Thread testThread = new Thread(() -> {
            try {
                // Allow Door Manager to finish subscribing
                Thread.sleep(1000);
                System.out.println("[DoorTest] Sending OPEN command.");
                bus.publish(testId, new Message(
                        Topics.MOVE_DOOR,
                        elevator,
                        new int[]{DoorProtocol.OPEN}
                ));
                // allow time for the door to open
                Thread.sleep(COMMAND_DELAY_MS);
                System.out.println("[DoorTest] Sending CLOSE command.");
                bus.publish(testId, new Message(
                        Topics.MOVE_DOOR,
                        elevator,
                        new int[]{DoorProtocol.CLOSE}
                ));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("[DoorTest] Test interrupted.");
            }
        });
        testThread.setName("DoorCommandTest");
        testThread.setDaemon(true);
        testThread.start();
    }
}

