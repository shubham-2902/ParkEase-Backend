package com.parkease.vehicle.repository;

import com.parkease.vehicle.entity.Vehicle;
import com.parkease.vehicle.enums.VehicleType;
import com.parkease.vehicle.support.VehicleTestData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"
})
class VehicleRepositoryTest {

    @Autowired
    private VehicleRepository vehicleRepository;

    @Test
    void findsVehiclesByOwnerPlateTypeAndFlags() {
        Vehicle activeEv = VehicleTestData.vehicle();
        activeEv.setId(null);
        activeEv.setIsEV(true);
        Vehicle inactive = VehicleTestData.vehicle();
        inactive.setId(null);
        inactive.setLicensePlate("KA01AB9999");
        inactive.setIsActive(false);
        vehicleRepository.save(activeEv);
        vehicleRepository.save(inactive);

        assertThat(vehicleRepository.existsByLicensePlate(VehicleTestData.LICENSE_PLATE)).isTrue();
        assertThat(vehicleRepository.findByLicensePlate(VehicleTestData.LICENSE_PLATE)).isPresent();
        assertThat(vehicleRepository.findByLicensePlateAndIsActiveTrue(VehicleTestData.LICENSE_PLATE)).isPresent();
        assertThat(vehicleRepository.findByOwnerId(VehicleTestData.OWNER_ID)).hasSize(2);
        assertThat(vehicleRepository.findByOwnerIdAndIsActiveTrue(VehicleTestData.OWNER_ID)).hasSize(1);
        assertThat(vehicleRepository.findByVehicleType(VehicleType.FOUR_WHEELER)).hasSize(2);
        assertThat(vehicleRepository.findByIsEVTrue()).hasSize(1);
        assertThat(vehicleRepository.findByOwnerIdAndIsEVTrueAndIsActiveTrue(VehicleTestData.OWNER_ID)).hasSize(1);
        assertThat(vehicleRepository.findByIsActiveTrue()).hasSize(1);
        assertThat(vehicleRepository.countByOwnerIdAndIsActiveTrue(VehicleTestData.OWNER_ID)).isOne();
    }
}
