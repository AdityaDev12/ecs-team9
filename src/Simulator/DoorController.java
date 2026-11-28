package Simulator;

import Protocol.DoorProtocol;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import java.util.function.IntConsumer;

public class DoorController {
    private static final int TICK_MS = 50; // door movement duration
    private final double speedPerMs;
    private final int elevator;
    private final DoorGUIMain gui;
    private final Timeline ticker;
    private boolean started = false;

    // reports door states to Manager
    private final IntConsumer statusReporter;

    // internal door movement
    private enum Motion {
        OPENING,
        CLOSING,
        STOPPED
    }

    private int lastPublishedState = -1;
    private double percentOpen = 0.0;
    private Motion motion = Motion.STOPPED;

    // constructor
    public DoorController(
            DoorGUIMain gui,
            int elevator,
            double fullTravelTimeMs,
            IntConsumer statusReporter) {

        if (gui == null || statusReporter == null) {
            throw new IllegalArgumentException(
                    "[DoorCtlr]: GUI and status reporter cannot be null"
            );
        }
        if (elevator < 1 || elevator > 4) {
            throw new IllegalArgumentException(
                    "[DoorCtlr]: Invalid elevator number"
            );
        }
        if (!Double.isFinite(fullTravelTimeMs) || fullTravelTimeMs <= 0) {
            throw new IllegalArgumentException(
                    "[DoorCtlr]: Door travel time must be positive and finite"
            );
        }

        this.gui = gui;
        this.elevator = elevator;
        this.speedPerMs = 100.0 / fullTravelTimeMs;
        this.statusReporter = statusReporter;

        ticker = new Timeline(
                new KeyFrame(
                        Duration.millis(TICK_MS),
                        event -> tick()
                )
        );
        ticker.setCycleCount(Timeline.INDEFINITE);
    }

    // start automatic door operation
    public void start() {
        if (started) {
            return;
        }
        started = true;
        gui.onDoorPositionChanged(0.0);
        updateStatus();
        updateState();
        ticker.play();
    }

    // stop animation timer when subsystem shuts down
    public void stop() {
        ticker.stop();
    }

    // execute OPEN command
    public void openDoor() {
        // door is already fully open
        if (percentOpen >= 100.0) {
            motion = Motion.STOPPED;
            updateState();
            updateStatus();
            return;
        }
        motion = Motion.OPENING;
        updateState();
        updateStatus();
    }

    // execute CLOSE command
    public void closeDoor() {
        // door is already fully closed
        if (percentOpen <= 0.0) {
            motion = Motion.STOPPED;
            updateState();
            updateStatus();
            return;
        }
        motion = Motion.CLOSING;
        updateState();
        updateStatus();
    }

    // automatic door movement
    private void tick() {
        moveDoor();
    }

    private void moveDoor() {
        if (motion == Motion.STOPPED) {
            return;
        }
        double movement = speedPerMs * TICK_MS;
        if (motion == Motion.OPENING) {
            percentOpen = Math.min(
                    100.0,
                    percentOpen + movement
            );
            if (percentOpen >= 100.0) {
                percentOpen = 100.0;
                motion = Motion.STOPPED;
                updateState();
            }
        } else if (motion == Motion.CLOSING) {
            percentOpen = Math.max(
                    0.0,
                    percentOpen - movement
            );
            if (percentOpen <= 0.0) {
                percentOpen = 0.0;
                motion = Motion.STOPPED;
                updateState();
            }
        }
        gui.onDoorPositionChanged(percentOpen / 100.0);
        updateStatus();
    }

    // determine/report current door state
    private void updateState() {
        if (motion == Motion.OPENING) {
            publishState(DoorProtocol.OPENING);
        } else if (motion == Motion.CLOSING) {
            publishState(DoorProtocol.CLOSING);
        } else if (percentOpen >= 100.0) {
            publishState(DoorProtocol.FULLY_OPEN);
        } else if (percentOpen <= 0.0) {
            publishState(DoorProtocol.FULLY_CLOSED);
        } else {
            publishState(DoorProtocol.STOPPED);
        }
    }

    // notify Manager when door state changes
    private void publishState(int state) {
        // avoid reporting unchanged state
        if (lastPublishedState == state) {
            return;
        }
        lastPublishedState = state;
        statusReporter.accept(state);
    }

    // update simulator's displayed status
    private void updateStatus() {
        String state;
        if (motion == Motion.OPENING) {
            state = "OPENING";
        } else if (motion == Motion.CLOSING) {
            state = "CLOSING";
        } else if (percentOpen >= 100.0) {
            state = "FULLY OPEN";
        } else if (percentOpen <= 0.0) {
            state = "FULLY CLOSED";
        } else {
            state = "STOPPED";
        }
        gui.setStatus("Elevator " + elevator + ": " + state);
    }

    // accessor
    public double getPercentOpen() {
        return percentOpen;
    }
}

