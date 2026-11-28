package Harness;

import SoftwareBus.SoftwareBus;

/**
 * The entry point for Door subsystem:
 *
 * configures elevator number, door movement speed, and
 * SoftwareBus connection setting. It establishes either
 * standalone or router-based SoftwareBus connection,
 * creates Door Manager, and starts Door subsystem and GUI
 *
 * optional DoorCommandTest is implemented here to simulate
 * commands and verify subsystem's basic operation
 */
public final class Main {
    public static void main(String[] args) {
        // Door subsystem configuration
        String routerIp = "127.0.0.1";
        int routerPort = 5001;
        int elevator = 1;
        double doorSpeed = 3000.0;

        // connection and testing options
        boolean useRouter = false;
        // CHANGE TO 'false' TO DEACTIVE TEST
        boolean runTest = true;

        // create Software Bus connection
        SoftwareBus bus;

        if (useRouter) {
            bus = new SoftwareBus(routerIp, routerPort);
            System.out.println("[DoorMain] Connecting to router "
                    + routerIp + ":" + routerPort);
        } else {
            bus = new SoftwareBus();
            System.out.println("[DoorMain] Starting standalone Door instance.");
        }

        // create Door Manager
        Manager manager = new Manager(bus, elevator, doorSpeed);

        // run simulated commands when testing
        if (runTest) {
            DoorCommandTest test = new DoorCommandTest(bus, elevator);
            test.start();
        }

        // start Door subsystem and GUI
        manager.start();
    }
}


