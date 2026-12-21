package uses;

import target.Target;

public class UsesCast {
    public void use(Object object) {
        ((Target) object).use();
    }
}
