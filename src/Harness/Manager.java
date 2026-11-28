package Harness;

import Archive.DoorSensor;
import Simulator.DoorGUIMain;
import SoftwareBus.SoftwareBus;
import SoftwareBus.Message;
import SoftwareBus.Topics;
import Protocol.DoorProtocol;
import Simulator.DoorController;
import Simulator.DoorSimulatorMain;
import javafx.application.Application;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import java.util.UUID;

public class Manager {
    private static final int POLL_INTERVAL_MS = 50;
    private final SoftwareBus bus;
    private final int elevator;
    private final double doorSpeed;
    private UUID managerId;
    private DoorController controller;
    private DoorGUIMain gui;
    private Timeline busPoller;
    private boolean obstructionActive = false;
    private boolean overweightActive = false;

    // constructor
    public Manager(
            SoftwareBus bus,
            int elevator,
            double doorSpeed) {
        if (bus == null) {
            throw new IllegalArgumentException(
                    "[DoorManager]: SoftwareBus cannot be null."
            );
        }
        if (elevator < 1 || elevator > 4) {
            throw new IllegalArgumentException(
                    "[DoorManager]: Elevator must be 1-4."
            );
        }
        if (!Double.isFinite(doorSpeed) || doorSpeed <= 0) {
            throw new IllegalArgumentException(
                    "[DoorManager]: Door speed must be positive."
            );
        }
        this.bus = bus;
        this.elevator = elevator;
        this.doorSpeed = doorSpeed;
    }

    // start Door subsystem
    public void start() {
        // register Manager with SoftwareBus
        managerId = bus.register();
        System.out.println(
                "[DoorManager] Connected to Software Bus."
        );
        System.out.println(
                "[DoorManager] Managing Elevator " + elevator
        );
        // subscribe to messages for this elevator
        bus.subscribe(
                managerId,
                Topics.MOVE_DOOR,
                elevator
        );
        // configure and launch Door GUI
        DoorSimulatorMain.configure(elevator, this::initializeDoor);
        Application.launch(DoorSimulatorMain.class);
    }

    // connect GUI and DoorController
    private void initializeDoor(DoorGUIMain doorGui) {
        gui = doorGui;
        controller = new DoorController(
                gui,
                elevator,
                doorSpeed,
                this::publishDoorStatus
        );
        controller.start();

        // begin receiving SoftwareBus messages
        startBusPolling();
    }

    // start periodic SoftwareBus polling
    private void startBusPolling() {
        busPoller = new Timeline(
                new KeyFrame(
                        Duration.millis(POLL_INTERVAL_MS),
                        event -> readMessages()
                )
        );
        busPoller.setCycleCount(Timeline.INDEFINITE);
        busPoller.play();
    }

    // receive/process incoming messages
    private void readMessages() {
        readMessages(Topics.MOVE_DOOR);
    }

    // process queued messages for a topic
    private void readMessages(int topic) {
        Message message;
        while ((message = bus.getMsg(
                managerId,
                topic,
                elevator
        )) != null) {
            int[] body = message.body();
            if (body == null || body.length == 0) {
                System.err.println(
                        "[DoorManager] Received an empty message for topic "
                                + topic
                );
                continue;
            }
            switch (topic) {
                case Topics.MOVE_DOOR ->
                        executeDoorCommand(body[0]);
                default ->
                        System.err.println(
                                "[DoorManager] Unexpected topic: " + topic
                        );
            }
        }
    }

    // send an incoming door command to DoorController
    private void executeDoorCommand(int command) {
        if (controller == null) {
            System.err.println(
                    "[DoorManager] Door controller is not ready."
            );
            return;
        }
        switch (command) {
            case DoorProtocol.OPEN -> {
                controller.openDoor();

                System.out.println(
                        "[DoorManager] Received OPEN command."
                );
            }
            case DoorProtocol.CLOSE -> {
                controller.closeDoor();
                System.out.println(
                        "[DoorManager] Received CLOSE command."
                );
            }
            default ->
                    System.err.println(
                            "[DoorManager] Unknown door command: " + command
                    );
        }
    }

    // update/publish obstruction sensor condition
    public void updateObstructionSensor(boolean active) {
        if (obstructionActive == active) {
            return;
        }
        obstructionActive = active;
        if (gui != null) {
            gui.setSensor(DoorSensor.OBSTRUCTION, active);
        }
        publishSensorStatus(Topics.OBSTRUCTION, active);
    }

    // update/publish overweight sensor condition
    public void updateOverweightSensor(boolean active) {
        if (overweightActive == active) {
            return;
        }
        overweightActive = active;
        if (gui != null) {
            gui.setSensor(DoorSensor.OVERLOAD, active);
        }
        publishSensorStatus(Topics.OVERWEIGHT, active);
    }

    // publish sensor condition through SoftwareBus
    private void publishSensorStatus(int topic, boolean active) {
        Message message = new Message(
                topic,
                elevator,
                new int[]{
                        active
                                ? DoorProtocol.SENSOR_ACTIVE
                                : DoorProtocol.SENSOR_CLEAR
                }
        );
        bus.publish(managerId, message);
        System.out.println(
                "[DoorManager] Published "
                        + (topic == Topics.OBSTRUCTION
                        ? "obstruction"
                        : "overweight")
                        + " sensor status: "
                        + active
        );
    }

    // publish door state changes through SoftwareBus
    private void publishDoorStatus(int state) {
        Message message = new Message(
                Topics.DOOR_STATE,
                elevator,
                new int[]{state}
        );
        bus.publish(managerId, message);
        System.out.println(
                "[DoorManager] Published door state: " + message
        );
    }

    // stop Door subsystem
    public void stop() {
        if (busPoller != null) {
            busPoller.stop();
        }
        if (controller != null) {
            controller.stop();
        }
    }
}

