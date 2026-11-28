package Harness;

import Simulator.DoorGUIMain;
import Simulator.DoorSensor;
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

/**
 * Coordinates communication and operation of Door subsystem:
 *
 * registers with SoftwareBus, subscribes to door movement commands,
 * forwards received OPEN and CLOSE commands to DoorController,
 * initializes Door GUI, manages SoftwareBus message polling,
 * publishes door state updates to other ECS components,
 * can report (in)active states of obstruction and overweight sensors
 *
 * Manager doesn't determine when or why doors should move; it
 * does not interpret conditions or determine their causes, it
 * executes OPEN/CLOSE commands received from other subsystems.
 */

public class Manager {
    private static final int POLL_INTERVAL_MS = 50;
    private final SoftwareBus bus;
    private final int elevator;
    private final double doorSpeed;
    private UUID managerId;
    private DoorController controller;
    private DoorGUIMain gui;
    private Timeline busPoller;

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
        // listen for sensor interactions from GUI
        gui.addListener(this::handleSensorChanged);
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

    /**
     * Handles sensor state changes reported by the Door GUI.
     *
     * publishes obstruction and overweight sensor updates
     * when their states are changed through user interaction
     */
    private void handleSensorChanged(
            DoorSensor sensor,
            boolean active,
            boolean fromUser) {
        // only publish sensor changes triggered through the GUI
        if (!fromUser) {
            return;
        }
        switch (sensor) {
            case OBSTRUCTION ->
                    publishSensorStatus(Topics.OBSTRUCTION, active);
            case OVERLOAD ->
                    publishSensorStatus(Topics.OVERWEIGHT, active);
            default -> {
                // door position sensors are handled separately
            }
        }
    }

    /**
     * Publishes the current status of an obstruction or overweight sensor
     * through the Software Bus.
     * @param topic the sensor topic (OBSTRUCTION or OVERWEIGHT)
     * @param active true if the sensor is active; false otherwise
     */
    private void publishSensorStatus(int topic, boolean active) {
        if (topic != Topics.OBSTRUCTION && topic != Topics.OVERWEIGHT) {
            System.err.println("[DoorManager] Invalid sensor topic: " + topic);
            return;
        }
        int status = active
                ? DoorProtocol.SENSOR_ACTIVE
                : DoorProtocol.SENSOR_CLEAR;
        Message message = new Message(
                topic,
                elevator,
                new int[]{status}
        );
        bus.publish(managerId, message);
        String sensorName = topic == Topics.OBSTRUCTION
                ? "obstruction"
                : "overweight";
        System.out.println(
                "[DoorManager] Published " + sensorName
                        + " sensor status: "
                        + (active ? "ACTIVE" : "INACTIVE")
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

