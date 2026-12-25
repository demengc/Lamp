package org.bukkit;

// Only the server version is needed for BukkitVersion's static initialization.
public final class Bukkit {
    public static Server getServer() {
        return () -> "26.4.1-R0.1-SNAPSHOT";
    }
}
