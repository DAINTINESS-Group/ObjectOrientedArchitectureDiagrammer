package uses;

import target.Shape;

public class UsesInnerClassInstanceof {
    public boolean isCircle(Object object) {
        return object instanceof Shape.Circle;
    }
}