package com.parkease.parkinglot.exception;

public class ParkingLotNotApprovedException extends RuntimeException {
    public ParkingLotNotApprovedException(String message) {
        super(message);
    }
}