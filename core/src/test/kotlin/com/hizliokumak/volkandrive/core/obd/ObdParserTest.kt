package com.hizliokumak.volkandrive.core.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ObdParserTest {
    private fun v(r: ObdReading) = (r as ObdReading.Value).value

    @Test fun rpm() = assertEquals(1726.0, v(ObdParser.parse(ObdPid.RPM, "41 0C 1A F8 \r\r>")), 0.001)
    @Test fun speed() = assertEquals(60.0, v(ObdParser.parse(ObdPid.SPEED, "41 0D 3C")), 0.001)
    @Test fun coolant() = assertEquals(83.0, v(ObdParser.parse(ObdPid.COOLANT_TEMP, "41 05 7B")), 0.001)
    @Test fun throttle() = assertEquals(100.0, v(ObdParser.parse(ObdPid.THROTTLE, "41 11 FF")), 0.001)
    @Test fun fuelLevelHalf() = assertEquals(50.2, v(ObdParser.parse(ObdPid.FUEL_LEVEL, "41 2F 80")), 0.1)

    @Test fun searchingNoiseIsIgnored() =
        assertEquals(1000.0, v(ObdParser.parse(ObdPid.RPM, "SEARCHING...\r41 0C 0F A0\r\r>")), 0.001)

    @Test fun noDataIsNotInvented() =
        assertEquals(ObdReading.NoData, ObdParser.parse(ObdPid.FUEL_LEVEL, "NO DATA\r\r>"))

    @Test fun errorsAreReported() {
        assertTrue(ObdParser.parse(ObdPid.RPM, "UNABLE TO CONNECT") is ObdReading.Error)
        assertTrue(ObdParser.parse(ObdPid.RPM, "?") is ObdReading.Error)
        assertTrue(ObdParser.parse(ObdPid.RPM, "") is ObdReading.Error)
    }

    @Test fun wrongPidOrTruncatedIsError() {
        assertTrue(ObdParser.parse(ObdPid.RPM, "41 0D 3C") is ObdReading.Error)
        assertTrue(ObdParser.parse(ObdPid.RPM, "41 0C 1A") is ObdReading.Error)
        assertTrue(ObdParser.parse(ObdPid.SPEED, "41 0D ZZ") is ObdReading.Error)
    }

    @Test fun supportedPidsBitmask() {
        val s = ObdParser.supportedPids("41 00 BE 1F A8 13")
        assertTrue("05" in s && "0C" in s && "0D" in s && "01" in s)
        assertFalse("02" in s)
        assertFalse("08" in s)
    }

    @Test fun supportedPidsGarbageIsEmpty() {
        assertEquals(emptySet<String>(), ObdParser.supportedPids("NO DATA"))
        assertEquals(emptySet<String>(), ObdParser.supportedPids("41 00 BE"))
    }

    @Test fun requestText() = assertEquals("010C", ObdPid.RPM.request)
}
