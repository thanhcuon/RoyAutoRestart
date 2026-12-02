package com.github.athanh.royAutoRestart;

import com.github.athanh.royAutoRestart.utils.VersionChecker;
import com.github.athanh.royAutoRestart.utils.VersionChecker.Status;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class VersionCheckerTest {

    @Test
    public void testUpToDate() {
        assertEquals(Status.UP_TO_DATE, VersionChecker.compareVersions("2.0.0", "2.0.0"));
        assertEquals(Status.UP_TO_DATE, VersionChecker.compareVersions("v2.0.0", "2.0"));
    }

    @Test
    public void testOutdated() {
        assertEquals(Status.OUTDATED, VersionChecker.compareVersions("2.0.0", "2.0.1"));
        assertEquals(Status.OUTDATED, VersionChecker.compareVersions("2.0.0", "2.1.0"));
        assertEquals(Status.OUTDATED, VersionChecker.compareVersions("2.0.0-SNAPSHOT", "2.0.0"));
    }

    @Test
    public void testAhead() {
        assertEquals(Status.AHEAD, VersionChecker.compareVersions("2.1.0", "2.0.0"));
        assertEquals(Status.AHEAD, VersionChecker.compareVersions("2.0.1", "2.0.0"));
        assertEquals(Status.AHEAD, VersionChecker.compareVersions("2.0.0", "2.0.0-SNAPSHOT"));
    }

    @Test
    public void testInvalidInputs() {
        assertEquals(Status.ERROR, VersionChecker.compareVersions(null, "2.0.0"));
        assertEquals(Status.ERROR, VersionChecker.compareVersions("2.0.0", null));
    }
}
