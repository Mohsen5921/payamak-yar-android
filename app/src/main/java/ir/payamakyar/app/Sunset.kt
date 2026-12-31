package ir.payamakyar.app

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

object Sunset {

    fun today(lat: Double, lon: Double): Pair<Long, Long> {
        val now = Calendar.getInstance()
        val day = now.get(Calendar.DAY_OF_YEAR)
        fun event(rise: Boolean): Long {
            val lngHour = lon / 15.0
            val target = if (rise) 6.0 else 18.0
            val t = day + (target - lngHour) / 24.0
            val m = 0.9856 * t - 3.289
            var l = (m + 1.916 * sin(Math.toRadians(m)) + 0.020 * sin(Math.toRadians(2*m)) + 282.634) % 360
            if (l < 0) l += 360
            var ra = Math.toDegrees(atan(0.91764 * tan(Math.toRadians(l)))) % 360
            if (ra < 0) ra += 360
            ra = (ra + floor(l/90)*90 - floor(ra/90)*90) / 15
            val sinDec = 0.39782 * sin(Math.toRadians(l))
            val cosDec = cos(asin(sinDec))
            val cosH = (cos(Math.toRadians(90.833)) - sinDec*sin(Math.toRadians(lat))) / (cosDec*cos(Math.toRadians(lat)))
            if (cosH !in -1.0..1.0) return now.timeInMillis
            val h = if (rise) (360.0 - Math.toDegrees(acos(cosH))) / 15.0 else Math.toDegrees(acos(cosH)) / 15.0
            val localMean = h + ra - 0.06571*t - 6.622
            val utc = (localMean - lngHour + 24.0) % 24.0
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.timeInMillis = now.timeInMillis
            cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis + (utc * 3600000.0).toLong()
        }
        return Pair(event(true), event(false))
    }

    fun next(lat: Double, lon: Double): Long {
        val now = Calendar.getInstance()
        val day = now.get(Calendar.DAY_OF_YEAR)
        val lngHour = lon / 15.0
        val t = day + (18.0 - lngHour) / 24.0
        val m = 0.9856 * t - 3.289
        var l = (m + 1.916 * sin(Math.toRadians(m)) + 0.020 * sin(Math.toRadians(2*m)) + 282.634) % 360
        if (l < 0) l += 360
        var ra = Math.toDegrees(atan(0.91764 * tan(Math.toRadians(l)))) % 360
        if (ra < 0) ra += 360
        ra = (ra + floor(l/90)*90 - floor(ra/90)*90) / 15
        val sinDec = 0.39782 * sin(Math.toRadians(l))
        val cosDec = cos(asin(sinDec))
        val cosH = (cos(Math.toRadians(90.833)) - sinDec*sin(Math.toRadians(lat))) / (cosDec*cos(Math.toRadians(lat)))
        if (cosH !in -1.0..1.0) return System.currentTimeMillis() + 86400000L
        val h = (360.0 - Math.toDegrees(acos(cosH))) / 15.0
        val localMean = h + ra - 0.06571*t - 6.622
        val utc = (localMean - lngHour + 24) % 24
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = now.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, utc.toInt())
        cal.set(Calendar.MINUTE, ((utc - utc.toInt()) * 60).toInt())
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        var result = cal.timeInMillis
        if (result <= System.currentTimeMillis()) result += 86400000L
        return result
    }
}