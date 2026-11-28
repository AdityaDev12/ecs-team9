package Simulator;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;
import java.util.function.Consumer;

public class DoorSimulatorMain extends Application {
    private static int elevator = 1;
    private static Consumer<DoorGUIMain> onGuiReady;

    public static void configure(
            int elevatorNumber,
            Consumer<DoorGUIMain> guiCallback) {
        if (elevatorNumber < 1 || elevatorNumber > 4) {
            throw new IllegalArgumentException(
                    "[DoorSimMain]: Invalid elevator number"
            );
        }
        if (guiCallback == null) {
            throw new IllegalArgumentException(
                    "[DoorSimMain]: GUI callback cannot be null"
            );
        }
        elevator = elevatorNumber;
        onGuiReady = guiCallback;
    }

    @Override
    public void start(Stage stage) {
        System.out.println(
                "[DoorSimMain] Starting Door Simulator for Elevator "
                        + elevator
        );

        // create one door GUI for the requested elevator
        DoorGUIMain gui = new DoorGUIMain();

        // build the door panel
        gui.attachDoorPanels(new DoorsGUI());
        gui.makeGUI();

        // create/display application window
        Scene scene = new Scene(
                gui.getRoot(),
                gui.getWidth(),
                gui.getHeight()
        );

        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.G) {
                gui.toggleGridVisible();
            }
        });

        stage.setTitle("ECS - Elevator " + elevator + " Door");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();

        // give GUI to the Manager to connect to the controller
        onGuiReady.accept(gui);
    }
}
