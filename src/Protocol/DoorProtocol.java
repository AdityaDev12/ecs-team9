package Protocol;

/**
 * defines constants used for communication between Door subsystem and
 * other ECS components. Also provides identifiers for door movement
 * commands, door operating states, and sensor status values
 */

public final class DoorProtocol {
    private DoorProtocol() {}

    // door commands carried in SoftwareBus messages
    public static final int OPEN = 1;
    public static final int CLOSE = 2;

    // internal door states reported through SoftwareBus
    public static final int OPENING = 1;
    public static final int CLOSING = 2;
    public static final int FULLY_OPEN = 3;
    public static final int FULLY_CLOSED = 4;
    public static final int STOPPED = 5;

    // boolean-equivalent sensor values carried in SoftwareBus message body
    public static final int SENSOR_CLEAR = 0;
    public static final int SENSOR_ACTIVE = 1;
}
