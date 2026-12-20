import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.pianojockl.lifeblog.ui.formatDate
import org.pianojockl.lifeblog.ui.formatDateTime
import org.pianojockl.lifeblog.ui.formatTimeRange
import org.pianojockl.lifeblog.ui.schemeLabel

class FormatTest {
    @Test
    fun formatsLocalTimestamps() {
        assertEquals("13.05.2010 22:30", formatDateTime("2010-05-13T22:30:12+02:00"))
        assertEquals("13.05.2010", formatDate("2010-05-13T20:30:12+00:00"))
        assertEquals("unbekannt", formatDateTime(null))
    }

    @Test
    fun formatsTimeRanges() {
        assertTrue(formatTimeRange("2010-01-01T00:00:00+00:00", "2012-05-01T00:00:00+00:00").contains("–"))
        assertTrue(formatTimeRange("2010-01-01T00:00:00+00:00", "2010-01-01T00:00:00+00:00").startsWith("seit"))
        assertEquals("Zeitraum unbekannt", formatTimeRange(null, null))
    }

    @Test
    fun labelsSchemes() {
        assertEquals("Telefon", schemeLabel("phone"))
        assertEquals("E-Mail", schemeLabel("email"))
    }
}
