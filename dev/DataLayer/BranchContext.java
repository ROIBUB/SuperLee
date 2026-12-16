package DataLayer;

import java.util.function.Supplier;

/**
 * The branch whose stock the current thread works with. Every branch keeps its products, orders
 * and sales in its own schema (branch_0, branch_1, ...). Set it before a transaction starts.
 */
public final class BranchContext {
    private static final ThreadLocal<Integer> CURRENT = new ThreadLocal<>();

    private BranchContext() {}

    public static Integer get() {
        return CURRENT.get();
    }

    public static void set(Integer branchId) {
        if (branchId == null) {
            CURRENT.remove();
        } else {
            CURRENT.set(branchId);
        }
    }

    public static <T> T call(int branchId, Supplier<T> work) {
        Integer previous = CURRENT.get();
        CURRENT.set(branchId);
        try {
            return work.get();
        } finally {
            set(previous);
        }
    }

    public static void run(int branchId, Runnable work) {
        call(branchId, () -> {
            work.run();
            return null;
        });
    }
}
