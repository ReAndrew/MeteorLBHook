package meteordevelopment.meteorclient.utils.world;

import net.minecraft.core.Direction;

public enum CardinalDirection {
    North, East, South, West;

    public static CardinalDirection fromDirection(Direction direction) {
        return switch (direction) {
            case NORTH -> North;
            case EAST -> East;
            case SOUTH -> South;
            case WEST -> West;
            default -> null;
        };
    }

    public Direction toDirection() {
        return switch (this) {
            case North -> Direction.NORTH;
            case East -> Direction.EAST;
            case South -> Direction.SOUTH;
            case West -> Direction.WEST;
        };
    }

    public CardinalDirection opposite() {
        return switch (this) {
            case North -> South;
            case East -> West;
            case South -> North;
            case West -> East;
        };
    }

    public static CardinalDirection fromYaw(float yaw) {
        return fromDirection(Direction.fromYRot(yaw));
    }
}
