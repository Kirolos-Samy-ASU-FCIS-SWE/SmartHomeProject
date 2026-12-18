package Core_Contracts;

import java.util.UUID;

/** Single source of UUID identity for every entity in the current run. */
public final class IdGenerator {
    private IdGenerator() {
    }

    public static String newId() {
        return UUID.randomUUID().toString();
    }
}
