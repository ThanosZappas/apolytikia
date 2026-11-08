package gr.apolytikia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetFitTest {
    @Test fun `badge counts the hymns not shown`() {
        assertNull(WidgetFit.moreBadge(1))
        assertNull(WidgetFit.moreBadge(0))
        assertEquals("+2", WidgetFit.moreBadge(3))
    }
}
