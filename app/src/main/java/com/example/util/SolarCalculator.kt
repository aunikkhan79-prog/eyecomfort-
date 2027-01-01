package com.example.util

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class SolarTimes(
    val sunriseMinutes: Int,
    val sunsetMinutes: Int,
)

data class CityLocation(
    val id: String,
    val nameBn: String,
    val latitude: Double,
    val longitude: Double,
    val utcOffsetHours: Double = 6.0,
)

/**
 * Pure offline solar sunrise/sunset calculator using standard zenith equations.
 * Requires zero INTERNET and zero location permissions.
 */
object SolarCalculator {

    val defaultCities: List<CityLocation> = listOf(
        CityLocation("dhaka", "ঢাকা", 23.8103, 90.4125, 6.0),
        CityLocation("chattogram", "চট্টগ্রাম", 22.3569, 91.7832, 6.0),
        CityLocation("sylhet", "সিলেট", 24.8949, 91.8687, 6.0),
        CityLocation("rajshahi", "রাজশাহী", 24.3745, 88.6042, 6.0),
        CityLocation("khulna", "খুলনা", 22.8456, 89.5403, 6.0),
        CityLocation("barishal", "বরিশাল", 22.7010, 90.3535, 6.0),
        CityLocation("rangpur", "রংপুর", 25.7439, 89.2752, 6.0),
        CityLocation("mymensingh", "ময়মনসিংহ", 24.7471, 90.4203, 6.0),
        CityLocation("kolkata", "কলকাতা", 22.5726, 88.3639, 5.5),
    )

    fun cityById(id: String): CityLocation =
        defaultCities.find { it.id == id } ?: defaultCities.first()

    fun calculate(
        latitude: Double,
        longitude: Double,
        calendar: Calendar = Calendar.getInstance(),
        utcOffsetHours: Double = TimeZone.getDefault().getOffset(calendar.timeInMillis) / 3_600_000.0,
    ): SolarTimes {
        val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
        val sunrise = computeEventMinutes(dayOfYear, latitude, longitude, utcOffsetHours, isSunrise = true)
        val sunset = computeEventMinutes(dayOfYear, latitude, longitude, utcOffsetHours, isSunrise = false)
        return SolarTimes(sunriseMinutes = sunrise, sunsetMinutes = sunset)
    }

    private fun computeEventMinutes(
        dayOfYear: Int,
        lat: Double,
        lon: Double,
        tzOffset: Double,
        isSunrise: Boolean,
    ): Int {
        val zenith = 90.833
        val lngHour = lon / 15.0
        val t = if (isSunrise) {
            dayOfYear + ((6.0 - lngHour) / 24.0)
        } else {
            dayOfYear + ((18.0 - lngHour) / 24.0)
        }

        val m = (0.9856 * t) - 3.289
        var l = m + (1.916 * sin(Math.toRadians(m))) + (0.020 * sin(Math.toRadians(2.0 * m))) + 282.634
        l = normalizeDegrees(l)

        var ra = Math.toDegrees(kotlin.math.atan(0.91764 * tan(Math.toRadians(l))))
        ra = normalizeDegrees(ra)
        val lQuadrant = floor(l / 90.0) * 90.0
        val raQuadrant = floor(ra / 90.0) * 90.0
        ra = (ra + (lQuadrant - raQuadrant)) / 15.0

        val sinDec = 0.39782 * sin(Math.toRadians(l))
        val cosDec = cos(kotlin.math.asin(sinDec))

        val cosH = (cos(Math.toRadians(zenith)) - (sinDec * sin(Math.toRadians(lat)))) /
            (cosDec * cos(Math.toRadians(lat)))

        if (cosH > 1.0) return if (isSunrise) 360 else 1080
        if (cosH < -1.0) return if (isSunrise) 360 else 1080

        val h = if (isSunrise) {
            (360.0 - Math.toDegrees(acos(cosH))) / 15.0
        } else {
            Math.toDegrees(acos(cosH)) / 15.0
        }

        val localMeanTime = h + ra - (0.06571 * t) - 6.622
        var utcTime = localMeanTime - lngHour
        while (utcTime < 0) utcTime += 24.0
        while (utcTime >= 24.0) utcTime -= 24.0

        var localTime = utcTime + tzOffset
        while (localTime < 0) localTime += 24.0
        while (localTime >= 24.0) localTime -= 24.0

        return (localTime * 60.0).toInt().coerceIn(0, 1439)
    }

    private fun normalizeDegrees(angle: Double): Double {
        var a = angle % 360.0
        if (a < 0) a += 360.0
        return a
    }

    /**
     * Computes schedule transition factor in [0f, 1f], where:
     * 1f = fully inside the scheduled night window,
     * 0f = outside the window,
     * intermediate values = smooth transition ramp at start and end.
     */
    fun scheduleTransitionFactor(
        currentMinuteOfDay: Int,
        startMinute: Int,
        endMinute: Int,
        transitionMinutes: Int,
    ): Float {
        val now = ((currentMinuteOfDay % 1440) + 1440) % 1440
        val start = ((startMinute % 1440) + 1440) % 1440
        val end = ((endMinute % 1440) + 1440) % 1440
        val windowLength = ((end - start) + 1440) % 1440
        if (windowLength == 0) return 0f

        val elapsedFromStart = ((now - start) + 1440) % 1440
        if (elapsedFromStart >= windowLength) return 0f

        val ramp = transitionMinutes.coerceIn(0, windowLength / 2)
        if (ramp == 0) return 1f

        val remainingToEnd = windowLength - elapsedFromStart
        return when {
            elapsedFromStart < ramp -> (elapsedFromStart.toFloat() / ramp.toFloat()).coerceIn(0f, 1f)
            remainingToEnd < ramp -> (remainingToEnd.toFloat() / ramp.toFloat()).coerceIn(0f, 1f)
            else -> 1f
        }
    }

    /**
     * Time-of-day brightness target when the device has no hardware ambient light sensor
     * (such as Samsung Galaxy A12).
     */
    fun timeOfDayBrightnessPercent(
        hourOfDay: Int,
        dayBrightnessPref: Int,
        eveningBrightnessPref: Int,
        nightBrightnessPref: Int,
    ): Int {
        return when (hourOfDay) {
            in 0..5 -> nightBrightnessPref
            in 6..8 -> ((nightBrightnessPref + dayBrightnessPref) / 2)
            in 9..16 -> dayBrightnessPref
            in 17..20 -> eveningBrightnessPref
            else -> nightBrightnessPref
        }.coerceIn(5, 100)
    }
}
