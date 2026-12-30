package uses;

import target.Factory;
import target.Target;

public class UsesForEachVariable {
    public void run() {
        for (Target target : Factory.makeAll()) {
            target.use();
        }
    }
}
