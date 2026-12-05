package com.kuet.kuet_connect.service.flyweight;

import java.util.Objects;

/**
 * Flyweight class representing immutable intrinsic metadata for a KUET academic department.
 * Extrinsic state (such as alumni counts and verification breakdowns) is kept separate.
 */
public final class DepartmentMetadataFlyweight {

    private final String code;
    private final String fullName;
    private final String faculty;
    private final String chartColor;

    public DepartmentMetadataFlyweight(String code, String fullName, String faculty, String chartColor) {
        this.code = Objects.requireNonNull(code, "Department code must not be null");
        this.fullName = Objects.requireNonNull(fullName, "Department full name must not be null");
        this.faculty = Objects.requireNonNull(faculty, "Faculty must not be null");
        this.chartColor = Objects.requireNonNull(chartColor, "Chart color must not be null");
    }

    public String getCode() {
        return code;
    }

    public String getFullName() {
        return fullName;
    }

    public String getFaculty() {
        return faculty;
    }

    public String getChartColor() {
        return chartColor;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DepartmentMetadataFlyweight that)) return false;
        return code.equals(that.code)
                && fullName.equals(that.fullName)
                && faculty.equals(that.faculty)
                && chartColor.equals(that.chartColor);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, fullName, faculty, chartColor);
    }
}
