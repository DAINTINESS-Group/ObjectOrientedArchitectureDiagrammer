package uses;

import helper.Util;

public class UsesMethodReference {
    public Runnable task() {
        return Util::help;
    }
}
