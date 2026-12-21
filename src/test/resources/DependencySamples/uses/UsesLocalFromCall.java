package uses;

import target.Factory;
import target.Target;

public class UsesLocalFromCall {
    public void run() {
        Target target = Factory.make();
        target.use();
    }
}
