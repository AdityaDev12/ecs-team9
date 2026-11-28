package Harness;

import SoftwareBus.SoftwareBus;


public final class Main {
    public static void main(String[] args) {

        String routerIp = "127.0.0.1";
        int routerPort = 5001;
        int elevator = 1;
        double doorSpeed = 3000.0;

        boolean useRouter = false;

        // read command-line arguments
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--router-ip" -> {
                    if (++i >= args.length) {
                        System.err.println("Missing router IP.");
                        return;
                    }
                    routerIp = args[i];
                    useRouter = true;
                }
                case "--router-port" -> {
                    if (++i >= args.length) {
                        System.err.println("Missing router port.");
                        return;
                    }
                    try {
                        routerPort = Integer.parseInt(args[i]);
                    } catch (NumberFormatException e) {
                        System.err.println("Router port must be an integer.");
                        return;
                    }
                }
                case "--elevator" -> {
                    if (++i >= args.length) {
                        System.err.println("Missing elevator number.");
                        return;
                    }
                    try {
                        elevator = Integer.parseInt(args[i]);
                    } catch (NumberFormatException e) {
                        System.err.println("Elevator must be an integer.");
                        return;
                    }
                }
                case "--door-speed" -> {
                    if (++i >= args.length) {
                        System.err.println("Missing door speed.");
                        return;
                    }
                    try {
                        doorSpeed = Double.parseDouble(args[i]);
                    } catch (NumberFormatException e) {
                        System.err.println("Door speed must be a number.");
                        return;
                    }
                }
                default -> {
                    System.err.println("Unknown argument: " + args[i]);
                    printUsage();
                    return;
                }
            }
        }

        // validate configuration
        if (routerPort < 1 || routerPort > 65535) {
            System.err.println("Invalid router port.");
            return;
        }
        if (elevator < 1 || elevator > 4) {
            System.err.println("Elevator must be 1-4.");
            return;
        }
        if (!Double.isFinite(doorSpeed) || doorSpeed <= 0) {
            System.err.println("Door speed must be positive.");
            return;
        }
        if (routerIp.isBlank()) {
            System.err.println("Router IP cannot be empty.");
            return;
        }

        // create SoftwareBus connection
        SoftwareBus bus;
        if (useRouter) {
            bus = new SoftwareBus(routerIp, routerPort);
            System.out.println("[Door] Connecting to router "
                    + routerIp + ":" + routerPort);
        } else {
            bus = new SoftwareBus();
            System.out.println("[Door] Starting standalone Door instance.");
        }

        // start one Door instance for the selected elevator
        Manager manager = new Manager(
                bus,
                elevator,
                doorSpeed
        );
        manager.start();
    }

    private static void printUsage() {
        System.out.println("""
                Usage: java Harness.Main
                    [--router-ip IP]
                    [--router-port PORT]
                    [--elevator 1-4]
                    [--door-speed MS]

                Without --router-ip, a local SoftwareBus is used.
                """);
    }
}


