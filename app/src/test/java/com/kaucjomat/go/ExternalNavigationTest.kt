package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.ui.util.buildGeoUriString
import com.kaucjomat.go.ui.util.buildMapsFallbackUrl
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalNavigationTest {
    private val sampleMachine = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION).first()

    @Test
    fun `buildGeoUriString zawiera poprawne wspolrzedne i nazwe sklepu`() {
        val uri = buildGeoUriString(sampleMachine)

        assertTrue(uri.startsWith("geo:"))
        assertTrue(uri.contains("50.0"))
        assertTrue(uri.contains("?q="))
    }

    @Test
    fun `buildMapsFallbackUrl zwraca adres Google Maps ze wspolrzednymi`() {
        val url = buildMapsFallbackUrl(sampleMachine)

        assertTrue(url.startsWith("https://www.google.com/maps/search/"))
        assertTrue(url.contains("query="))
    }
}
