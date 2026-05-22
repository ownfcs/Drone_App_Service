package com.agrispray.farmer

import android.location.Location

enum class ZoneType(
    val titleRes: Int,
    val descRes: Int,
    val icon: String,
    val bgColor: String,
    val textColor: String,
    val canBook: Boolean
) {

    GREEN(
        R.string.green_zone,
        R.string.green_zone_desc,
        "🛡️",
        "#E8F5E9",
        "#1B5E20",
        true
    ),

    YELLOW(
        R.string.yellow_zone,
        R.string.yellow_zone_desc,
        "⚠️",
        "#FFF9C4",
        "#FBC02D",
        true
    ),

    ORANGE(
        R.string.orange_zone,
        R.string.orange_zone_desc,
        "🟠",
        "#FFE0B2",
        "#E65100",
        true
    ),

    RED(
        R.string.red_zone,
        R.string.red_zone_desc,
        "🚫",
        "#FFEBEE",
        "#B71C1C",
        false
    )
}

data class GeoZone(
    val name: String,
    val lat: Double,
    val lng: Double,
    val redRadius: Float,      // km
    val orangeRadius: Float,   // km
    val yellowRadius: Float    // km
)

object ZoneHelper {

    // Real-world restricted zones
    private val restrictedZones = listOf(

        // Andhra Pradesh & Telangana
        GeoZone("Vizag Airport", 17.7214, 83.2186, 12f, 16f, 20f),
        GeoZone("Hyderabad Airport", 17.2403, 78.4294, 12f, 16f, 20f),
        GeoZone("Vijayawada Airport", 16.5304, 80.7961, 12f, 16f, 20f),
        GeoZone("Rajahmundry Airport", 17.1105, 81.8179, 12f, 16f, 20f),
        GeoZone("Tirupati Airport", 13.6323, 79.5433, 12f, 16f, 20f),

        // North India
        GeoZone("Delhi IGI Airport", 28.5562, 77.1000, 12f, 16f, 20f),
        GeoZone("Jaipur Airport", 26.8242, 75.8122, 12f, 16f, 20f),

        // West India
        GeoZone("Mumbai Airport", 19.0896, 72.8656, 12f, 16f, 20f),
        GeoZone("Pune Airport", 18.5820, 73.9197, 12f, 16f, 20f),

        // South India
        GeoZone("Bangalore Airport", 13.1986, 77.7066, 12f, 16f, 20f),
        GeoZone("Chennai Airport", 12.9941, 80.1709, 12f, 16f, 20f),

        // East India
        GeoZone("Kolkata Airport", 22.6520, 88.4467, 12f, 16f, 20f)
    )

    fun detectZone(latitude: Double, longitude: Double): ZoneType {

        // ---------------------------
        // REAL GPS BASED DETECTION
        // ---------------------------

        var closestType = ZoneType.GREEN

        for (zone in restrictedZones) {

            val results = FloatArray(1)

            Location.distanceBetween(
                latitude,
                longitude,
                zone.lat,
                zone.lng,
                results
            )

            val distanceInKm = results[0] / 1000

            when {

                // RED ZONE
                distanceInKm <= zone.redRadius -> {
                    return ZoneType.RED
                }

                // ORANGE ZONE
                distanceInKm <= zone.orangeRadius -> {
                    closestType = ZoneType.ORANGE
                }

                // YELLOW ZONE
                distanceInKm <= zone.yellowRadius -> {

                    // only upgrade if not already ORANGE
                    if (closestType != ZoneType.ORANGE) {
                        closestType = ZoneType.YELLOW
                    }
                }
            }
        }

        // ---------------------------
        // FALLBACK MOCK LOGIC
        // ---------------------------

        if (closestType == ZoneType.GREEN) {

            val fraction = latitude - latitude.toInt()

            closestType = when {
                fraction > 0.8 -> ZoneType.RED
                fraction > 0.6 -> ZoneType.ORANGE
                fraction > 0.4 -> ZoneType.YELLOW
                else -> ZoneType.GREEN
            }
        }

        return closestType
    }
}