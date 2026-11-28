package SoftwareBus;

/**
 * Class that contains values for all topics.
 */
public class  Topics {
    // Command Center:
    public static final int ELEVATOR_START = 1;

    // Elevator Controller:
    public static final int ARRIVED = 2;
    public static final int MOVE_DOOR = 3;
    public static final int MOTION_COMMAND = 4;
    public static final int BEEP = 6;
    public static final int BUZZER = 7;

    // Door:
    public static final int DOOR_STATE = 8;
    public static final int OBSTRUCTION = 9;
    public static final int OVERWEIGHT = 10;

    // Motor:
    public static final int ALIGNMENT = 11;
    public static final int STOPPED = 12;

    // Cabin Panel:
    public static final int FLOOR_BUTTON = 13;
    public static final int KEY_STATUS = 14;

    // Hall Panel:
    public static final int REQUEST = 15;

    // Control Center:
    public static final int GO_TO = 16;
    public static final int SERVICE = 17;
    public static final int CLEAR_BUTTON = 18;

    // Command Center and Hall Panel
    public static final int FIRE = 911;

}
