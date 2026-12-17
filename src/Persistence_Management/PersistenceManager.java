package Persistence_Management;

import User_Household.User;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Simple file persistence for the whole User -> House object graph.
 * It keeps the project self-contained: no database or external library.
 */
public final class PersistenceManager {
    private PersistenceManager() {
    }

    public static boolean saveUsers(List<User> users, Path filePath) throws IOException {
        if (users == null) {
            throw new IllegalArgumentException("users is required");
        }
        if (filePath == null) {
            throw new IllegalArgumentException("filePath is required");
        }

        Path parent = filePath.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(filePath.toFile()))) {
            out.writeObject(new ArrayList<>(users));
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    public static List<User> loadUsers(Path filePath) throws IOException, ClassNotFoundException {
        if (filePath == null) {
            throw new IllegalArgumentException("filePath is required");
        }
        if (!Files.exists(filePath)) {
            return Collections.emptyList();
        }

        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(filePath.toFile()))) {
            Object data = in.readObject();
            if (!(data instanceof List<?>)) {
                throw new IOException("Invalid persistence file format");
            }
            List<User> users = new ArrayList<>();
            for (Object item : (List<?>) data) {
                if (!(item instanceof User)) {
                    throw new IOException("Persistence file contains a non-user object");
                }
                users.add((User) item);
            }
            return users;
        }
    }
}
