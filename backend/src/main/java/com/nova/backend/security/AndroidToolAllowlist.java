package com.nova.backend.security;

import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Security Allowlist for approved Android applications.
 *
 * GUARANTEE:
 * NOVA can ONLY launch applications explicitly registered in this allowlist.
 * Arbitrary package injection or unapproved application launches are strictly rejected.
 */
@Component
public class AndroidToolAllowlist {

    private final Map<String, String> friendlyNameToPackage = new HashMap<>();
    private final Set<String> allowedPackages = new HashSet<>();

    public AndroidToolAllowlist() {
        // Registered approved apps
        registerApp("youtube", "com.google.android.youtube");
        registerApp("chrome", "com.android.chrome");
        registerApp("calculator", "com.google.android.calculator");
        registerApp("calculator_alt", "com.android.calculator2");
        registerApp("clock", "com.google.android.deskclock");
        registerApp("clock_alt", "com.android.deskclock");
        registerApp("spotify", "com.spotify.music");
    }

    private void registerApp(String alias, String packageName) {
        friendlyNameToPackage.put(alias.toLowerCase(), packageName);
        allowedPackages.add(packageName);
    }

    /**
     * Checks if a given package name is in the security allowlist.
     */
    public boolean isPackageAllowed(String packageName) {
        if (packageName == null || packageName.isBlank()) {
            return false;
        }
        String lower = packageName.trim().toLowerCase();
        return allowedPackages.contains(lower) || friendlyNameToPackage.containsKey(lower) || friendlyNameToPackage.containsValue(lower);
    }

    /**
     * Resolves an app name or alias to its canonical package name.
     */
    public String resolvePackageName(String nameOrPackage) {
        if (nameOrPackage == null) return null;
        String lower = nameOrPackage.trim().toLowerCase();

        if (friendlyNameToPackage.containsKey(lower)) {
            return friendlyNameToPackage.get(lower);
        }

        for (Map.Entry<String, String> entry : friendlyNameToPackage.entrySet()) {
            if (lower.contains(entry.getKey()) || entry.getValue().toLowerCase().equals(lower)) {
                return entry.getValue();
            }
        }

        if (allowedPackages.contains(lower)) {
            return lower;
        }

        return nameOrPackage;
    }

    public Set<String> getAllowedPackages() {
        return Collections.unmodifiableSet(allowedPackages);
    }
}
