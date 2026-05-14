package com.parkease.vehicle.exception;

public class UnauthorizedVehicleAccessException extends RuntimeException {
    public UnauthorizedVehicleAccessException(String message) { super(message); }
}