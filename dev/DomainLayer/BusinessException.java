package DomainLayer;

/** A request that the business rules reject. The message is written for the user. */
public class BusinessException extends RuntimeException {
    public enum Kind { NOT_FOUND, CONFLICT, RULE_VIOLATION }

    private final Kind kind;

    public BusinessException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public static BusinessException notFound(String message) {
        return new BusinessException(Kind.NOT_FOUND, message);
    }

    /** The state changed, or somebody else was faster. */
    public static BusinessException conflict(String message) {
        return new BusinessException(Kind.CONFLICT, message);
    }

    public static BusinessException rule(String message) {
        return new BusinessException(Kind.RULE_VIOLATION, message);
    }

    public Kind getKind() {
        return kind;
    }
}
