package uses;

import target.Target;

public class UsesClassLiteral {
    public String name() {
        return Target.class.getSimpleName();
    }
}
