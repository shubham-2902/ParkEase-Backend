package com.parkease.parkinglot.util;

import org.springframework.stereotype.Component;

/**
 * HaversineUtil — calculates straight-line distance between two GPS points.
 *
 * The Haversine formula accounts for the Earth's curvature.
 * Used for validating coordinates and computing distances in the service layer.
 *
 * Note: The actual proximity DB query uses MySQL's native Haversine formula
 * for performance. This util is for in-Java calculations.
 *
 * Formula:
 *   a = sin²(Δlat/2) + cos(lat1) * cos(lat2) * sin²(Δlon/2)
 *   c = 2 * atan2(√a, √(1−a))
 *   d = R * c   where R = 6371 km (Earth's radius)
 */
@Component
public class HaversineUtil {

    // Earth's radius in kilometres
    private static final double EARTH_RADIUS_KM = 6371.0;

    /**
     * Calculates the distance in kilometres between two GPS coordinates.
     *
     * @param lat1 Latitude of point 1  (degrees)
     * @param lon1 Longitude of point 1 (degrees)
     * @param lat2 Latitude of point 2  (degrees)
     * @param lon2 Longitude of point 2 (degrees)
     * @return Distance in kilometres
     */
    public double calculateDistance(double lat1, double lon1,
                                     double lat2, double lon2) {
        // Convert degrees to radians
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double radLat1 = Math.toRadians(lat1);
        double radLat2 = Math.toRadians(lat2);

        // Haversine formula
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(radLat1) * Math.cos(radLat2)
                 * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }

    /**
     * Checks if a point is within a given radius of a reference point.
     *
     * @param refLat    Reference latitude
     * @param refLon    Reference longitude
     * @param targetLat Target latitude
     * @param targetLon Target longitude
     * @param radiusKm  Search radius in kilometres
     * @return true if target is within radius
     */
    public boolean isWithinRadius(double refLat, double refLon,
                                   double targetLat, double targetLon,
                                   double radiusKm) {
        return calculateDistance(refLat, refLon, targetLat, targetLon) <= radiusKm;
    }

    /**
     * Validates that latitude and longitude values are within valid ranges.
     *
     * @param latitude  Must be between -90 and 90
     * @param longitude Must be between -180 and 180
     * @return true if valid
     */
    public boolean isValidCoordinate(double latitude, double longitude) {
        return latitude  >= -90  && latitude  <= 90
            && longitude >= -180 && longitude <= 180;
    }
}