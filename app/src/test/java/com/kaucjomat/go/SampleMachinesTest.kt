package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.local.distanceMetersBetween
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleMachinesTest {
    @Test
    fun `distanceMetersBetween zwraca zero dla tego samego punktu`() {
        val dist = distanceMetersBetween(50.0412, 21.9991, 50.0412, 21.9991)
        assertEquals(0, dist)
    }

    @Test
    fun `withDistancesFrom sortuje kaucjomaty rosnaco po odleglosci`() {
        val list = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION)

        assertTrue(list.size >= 17)
        val distances = list.mapNotNull { it.distanceMeters }
        assertEquals(list.size, distances.size)
        assertTrue(distances.zipWithNext().all { (a, b) -> a <= b })
    }
}
