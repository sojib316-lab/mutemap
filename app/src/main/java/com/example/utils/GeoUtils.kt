package com.example.utils

import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {

    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun isValidLatitude(lat: Double?): Boolean = lat != null && !lat.isNaN() && lat in -90.0..90.0

    fun isValidLongitude(lon: Double?): Boolean = lon != null && !lon.isNaN() && lon in -180.0..180.0

    fun formatCoordinates(lat: Double, lon: Double): String {
        return String.format(Locale.US, "%.5f, %.5f", lat, lon)
    }

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    /**
     * Generates a ring of (lat, lon) points approximating a circle of [radiusMeters] around [centerLat, centerLon].
     */
    fun circlePolygonPoints(
        centerLat: Double,
        centerLon: Double,
        radiusMeters: Double,
        pointsCount: Int = 48
    ): List<Pair<Double, Double>> {
        val latRad = Math.toRadians(centerLat)
        val lonRad = Math.toRadians(centerLon)
        val angularDistance = radiusMeters / EARTH_RADIUS_METERS

        return (0 until pointsCount).map { i ->
            val bearing = 2.0 * Math.PI * i / pointsCount
            val destLat = kotlin.math.asin(
                sin(latRad) * cos(angularDistance) +
                    cos(latRad) * sin(angularDistance) * cos(bearing)
            )
            val destLon = lonRad + atan2(
                sin(bearing) * sin(angularDistance) * cos(latRad),
                cos(angularDistance) - sin(latRad) * sin(destLat)
            )
            Math.toDegrees(destLat) to Math.toDegrees(destLon)
        }
    }
}
