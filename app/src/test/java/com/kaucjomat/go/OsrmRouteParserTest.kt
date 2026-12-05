package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.remote.OsrmRouteRepository
import com.kaucjomat.go.domain.model.TravelMode
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OsrmRouteParserTest {

    @Test
    fun parseOsrmRouteJsonExtractsDistanceDurationAndGeometry() {
        val machine = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION).first()
        val json = """
            {
              "code": "Ok",
              "routes": [
                {
                  "distance": 620.4,
                  "duration": 460.0,
                  "geometry": {
                    "type": "LineString",
                    "coordinates": [
                      [21.9991, 50.0412],
                      [22.0080, 50.0360],
                      [22.0165, 50.0308]
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val route = OsrmRouteRepository.parseOsrmRouteJson(json, machine, TravelMode.WALK)

        assertNotNull(route)
        assertEquals(620, route!!.distanceMeters)
        assertEquals(8, route.durationMinutes)
        assertEquals(3, route.points.size)
        assertFalse(route.isFallbackLine)
    }

    @Test
    fun buildFallbackRouteCalculatesPositiveEtaAndTwoPoints() {
        val machine = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION).first()

        val fallback = OsrmRouteRepository.buildFallbackRoute(
            origin = DEFAULT_USER_LOCATION,
            destination = machine,
            mode = TravelMode.DRIVE,
        )

        assertEquals(2, fallback.points.size)
        assertTrue(fallback.distanceMeters > 0)
        assertTrue(fallback.durationMinutes >= 1)
        assertTrue(fallback.isFallbackLine)
    }
}
