package com.kuet.kuet_connect.service.flyweight;

import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Flyweight Factory managing shared, immutable {@link DepartmentMetadataFlyweight} instances
 * in a thread-safe cache so identical department codes always reuse the same instance.
 */
@Component
public class DepartmentMetadataFlyweightFactory {

    public static final String UNSPECIFIED_CODE = "UNSPECIFIED";

    private final ConcurrentMap<String, DepartmentMetadataFlyweight> cache = new ConcurrentHashMap<>();

    public DepartmentMetadataFlyweightFactory() {
        register("CSE", "Computer Science and Engineering", "Electrical and Electronic Engineering", "#0d47a1");
        register("EEE", "Electrical and Electronic Engineering", "Electrical and Electronic Engineering", "#1976d2");
        register("ECE", "Electronics and Communication Engineering", "Electrical and Electronic Engineering", "#0288d1");
        register("BME", "Biomedical Engineering", "Electrical and Electronic Engineering", "#00897b");
        register("ME", "Mechanical Engineering", "Mechanical Engineering", "#2e7d32");
        register("IPE", "Industrial Engineering and Management", "Mechanical Engineering", "#558b2f");
        register("TE", "Textile Engineering", "Mechanical Engineering", "#f57c00");
        register("LE", "Leather Engineering", "Mechanical Engineering", "#ef6c00");
        register("MSE", "Materials Science and Engineering", "Mechanical Engineering", "#6d4c41");
        register("CE", "Civil Engineering", "Civil Engineering", "#5e35b1");
        register("URP", "Urban and Regional Planning", "Civil Engineering", "#8e24aa");
        register("BECM", "Building Engineering and Construction Management", "Civil Engineering", "#c2185b");
        register(UNSPECIFIED_CODE, "Unspecified Department", "General", "#607d8b");
    }

    private void register(String code, String fullName, String faculty, String chartColor) {
        cache.put(code, new DepartmentMetadataFlyweight(code, fullName, faculty, chartColor));
    }

    /**
     * Returns the shared Flyweight instance for the given department code.
     * Null or blank codes map to {@link #UNSPECIFIED_CODE}.
     */
    public DepartmentMetadataFlyweight getDepartmentMetadata(String departmentCode) {
        String normalized = normalizeCode(departmentCode);
        return cache.computeIfAbsent(normalized, code ->
                new DepartmentMetadataFlyweight(code, "Department of " + code, "Other", "#78909c"));
    }

    public int getCacheSize() {
        return cache.size();
    }

    public Collection<DepartmentMetadataFlyweight> getCachedDepartments() {
        return Collections.unmodifiableCollection(cache.values());
    }

    private String normalizeCode(String departmentCode) {
        if (departmentCode == null || departmentCode.isBlank()) {
            return UNSPECIFIED_CODE;
        }
        return departmentCode.trim().toUpperCase(Locale.ROOT);
    }
}
