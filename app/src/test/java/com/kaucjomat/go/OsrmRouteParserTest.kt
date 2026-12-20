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

    @Test
    fun buildEndpointCandidatesUsesSeparateFootAndCarRoutingServers() {
        val machine = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION).first()

        val walkCandidates = OsrmRouteRepository.buildEndpointCandidates(
            origin = DEFAULT_USER_LOCATION,
            destination = machine,
            mode = TravelMode.WALK,
        )
        val driveCandidates = OsrmRouteRepository.buildEndpointCandidates(
            origin = DEFAULT_USER_LOCATION,
            destination = machine,
            mode = TravelMode.DRIVE,
        )

        assertTrue(walkCandidates.first().url.contains("routing.openstreetmap.de/routed-foot/route/v1/foot/"))
        assertFalse(walkCandidates.first().isCarOnlyFallback)
        assertTrue(driveCandidates.first().url.contains("routing.openstreetmap.de/routed-car/route/v1/driving/"))
        assertFalse(driveCandidates.first().isCarOnlyFallback)
        assertTrue(walkCandidates.last().isCarOnlyFallback)
    }

    @Test
    fun parseOsrmRouteJsonCorrectsCarSpeedDurationWhenInWalkMode() {
        val machine = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION).first()
        // Symulacja odpowiedzi z car-only OSRM: 2622 m w 291 s (~5 min jazdy autem)
        val carLikeJson = """
            {
              "code": "Ok",
              "routes": [
                {
                  "distance": 2622.5,
                  "duration": 291.7,
                  "geometry": {
                    "type": "LineString",
                    "coordinates": [
                      [21.0122, 52.2297],
                      [21.0222, 52.2397]
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val walkRoute = OsrmRouteRepository.parseOsrmRouteJson(carLikeJson, machine, TravelMode.WALK)
        val driveRoute = OsrmRouteRepository.parseOsrmRouteJson(carLikeJson, machine, TravelMode.DRIVE)

        assertNotNull(walkRoute)
        assertNotNull(driveRoute)
        assertEquals(5, driveRoute!!.durationMinutes)
        assertEquals(34, walkRoute!!.durationMinutes)
        assertTrue(walkRoute.durationMinutes > driveRoute.durationMinutes * 4)
    }

    @Test
    fun buildFallbackRouteReturnsLongerDurationForWalkThanDrive() {
        val farMachine = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION)
            .maxBy { it.distanceMeters ?: 0 }

        val walk = OsrmRouteRepository.buildFallbackRoute(DEFAULT_USER_LOCATION, farMachine, TravelMode.WALK)
        val drive = OsrmRouteRepository.buildFallbackRoute(DEFAULT_USER_LOCATION, farMachine, TravelMode.DRIVE)

        assertTrue(walk.durationMinutes > drive.durationMinutes)
    }
}
