package target;

import java.util.List;

public class Factory {
    public static Target make() {
        return new Target();
    }

    public static List<Target> makeAll() {
        return List.of(new Target());
    }
}
