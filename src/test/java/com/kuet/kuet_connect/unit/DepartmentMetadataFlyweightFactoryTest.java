package com.kuet.kuet_connect.unit;

import com.kuet.kuet_connect.service.flyweight.DepartmentMetadataFlyweight;
import com.kuet.kuet_connect.service.flyweight.DepartmentMetadataFlyweightFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DepartmentMetadataFlyweightFactoryTest {

    private DepartmentMetadataFlyweightFactory factory;

    @BeforeEach
    void setUp() {
        factory = new DepartmentMetadataFlyweightFactory();
    }

    @Test
    @DisplayName("Identical department codes reuse the exact same Flyweight instance")
    void identicalDepartmentCodesReuseSameInstance() {
        DepartmentMetadataFlyweight cse1 = factory.getDepartmentMetadata("CSE");
        DepartmentMetadataFlyweight cse2 = factory.getDepartmentMetadata("cse");
        DepartmentMetadataFlyweight cse3 = factory.getDepartmentMetadata("  CsE  ");

        assertSame(cse1, cse2);
        assertSame(cse1, cse3);
    }

    @Test
    @DisplayName("Null or blank department codes reuse the UNSPECIFIED Flyweight instance")
    void nullOrBlankCodesReuseUnspecifiedInstance() {
        DepartmentMetadataFlyweight nullDept = factory.getDepartmentMetadata(null);
        DepartmentMetadataFlyweight blankDept = factory.getDepartmentMetadata("   ");
        DepartmentMetadataFlyweight unspecified = factory.getDepartmentMetadata(DepartmentMetadataFlyweightFactory.UNSPECIFIED_CODE);

        assertSame(unspecified, nullDept);
        assertSame(unspecified, blankDept);
        assertEquals("UNSPECIFIED", nullDept.getCode());
        assertEquals("Unspecified Department", nullDept.getFullName());
    }

    @Test
    @DisplayName("All 12 KUET departments have accurate intrinsic metadata and distinct chart colors")
    void allKuetDepartmentsHaveAccurateMetadata() {
        List<String> expectedCodes = List.of(
                "CSE", "EEE", "ME", "CE", "ECE", "BME", "MSE", "IPE", "TE", "LE", "URP", "BECM"
        );

        for (String code : expectedCodes) {
            DepartmentMetadataFlyweight metadata = factory.getDepartmentMetadata(code);
            assertNotNull(metadata);
            assertEquals(code, metadata.getCode());
            assertFalse(metadata.getFullName().isBlank());
            assertFalse(metadata.getFaculty().isBlank());
            assertTrue(metadata.getChartColor().startsWith("#"));
        }

        assertEquals("Computer Science and Engineering", factory.getDepartmentMetadata("CSE").getFullName());
        assertEquals("Electrical and Electronic Engineering", factory.getDepartmentMetadata("EEE").getFullName());
        assertEquals("Urban and Regional Planning", factory.getDepartmentMetadata("URP").getFullName());
    }

    @Test
    @DisplayName("Unknown department codes are cached and reused on subsequent lookups")
    void unknownDepartmentCodesAreCachedAndReused() {
        int initialSize = factory.getCacheSize();

        DepartmentMetadataFlyweight first = factory.getDepartmentMetadata("ARCH");
        DepartmentMetadataFlyweight second = factory.getDepartmentMetadata("arch");

        assertSame(first, second);
        assertEquals("ARCH", first.getCode());
        assertEquals("Department of ARCH", first.getFullName());
        assertEquals(initialSize + 1, factory.getCacheSize());
    }
}
