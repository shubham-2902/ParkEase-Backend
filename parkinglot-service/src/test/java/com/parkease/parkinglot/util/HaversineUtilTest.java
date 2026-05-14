package com.parkease.parkinglot.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HaversineUtilTest {

    private final HaversineUtil haversineUtil = new HaversineUtil();

    @Test
    void calculatesZeroDistanceForSameCoordinate() {
        double distance = haversineUtil.calculateDistance(12.9716, 77.5946, 12.9716, 77.5946);

        assertThat(distance).isZero();
    }

    @Test
    void calculatesDistanceBetweenBengaluruAndMysuru() {
        double distance = haversineUtil.calculateDistance(12.9716, 77.5946, 12.2958, 76.6394);

        assertThat(distance).isBetween(125.0, 145.0);
    }

    @Test
    void detectsRadiusMembership() {
        assertThat(haversineUtil.isWithinRadius(12.9716, 77.5946, 12.9750, 77.6050, 2.0)).isTrue();
        assertThat(haversineUtil.isWithinRadius(12.9716, 77.5946, 12.2958, 76.6394, 10.0)).isFalse();
    }

    @Test
    void validatesCoordinateBounds() {
        assertThat(haversineUtil.isValidCoordinate(90.0, 180.0)).isTrue();
        assertThat(haversineUtil.isValidCoordinate(-90.0, -180.0)).isTrue();
        assertThat(haversineUtil.isValidCoordinate(90.1, 77.0)).isFalse();
        assertThat(haversineUtil.isValidCoordinate(12.0, 180.1)).isFalse();
    }
}
