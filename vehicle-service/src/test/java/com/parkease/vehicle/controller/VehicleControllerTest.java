package com.parkease.vehicle.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.parkease.vehicle.dto.request.RegisterVehicleRequest;
import com.parkease.vehicle.enums.VehicleType;
import com.parkease.vehicle.exception.GlobalExceptionHandler;
import com.parkease.vehicle.exception.VehicleNotFoundException;
import com.parkease.vehicle.service.VehicleService;
import com.parkease.vehicle.support.VehicleTestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class VehicleControllerTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private VehicleService vehicleService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        vehicleService = mock(VehicleService.class);
        VehicleController controller = new VehicleController();
        ReflectionTestUtils.setField(controller, "vehicleService", vehicleService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void registerVehicleReturnsCreatedVehicle() throws Exception {
        when(vehicleService.registerVehicle(VehicleTestData.validControllerRequest(), VehicleTestData.OWNER_ID))
                .thenReturn(VehicleTestData.response());

        mockMvc.perform(post("/api/v1/vehicles")
                        .header("X-User-Id", VehicleTestData.OWNER_ID)
                        .header("X-User-Role", "DRIVER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(VehicleTestData.validControllerRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.licensePlate").value(VehicleTestData.LICENSE_PLATE));
    }

    @Test
    void registerVehicleReturnsValidationErrors() throws Exception {
        RegisterVehicleRequest request = VehicleTestData.validControllerRequest();
        request.setLicensePlate("a");
        request.setMake("");

        mockMvc.perform(post("/api/v1/vehicles")
                        .header("X-User-Id", VehicleTestData.OWNER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.fieldErrors.licensePlate").exists())
                .andExpect(jsonPath("$.fieldErrors.make").exists());
    }

    @Test
    void getVehicleByIdReturnsVehicle() throws Exception {
        when(vehicleService.getVehicleById(1L, VehicleTestData.OWNER_ID)).thenReturn(VehicleTestData.response());

        mockMvc.perform(get("/api/v1/vehicles/{id}", 1L)
                        .header("X-User-Id", VehicleTestData.OWNER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerId").value(VehicleTestData.OWNER_ID));
    }

    @Test
    void getVehicleByIdMapsNotFoundException() throws Exception {
        when(vehicleService.getVehicleById(404L, VehicleTestData.OWNER_ID))
                .thenThrow(new VehicleNotFoundException("Vehicle not found with id: 404"));

        mockMvc.perform(get("/api/v1/vehicles/{id}", 404L)
                        .header("X-User-Id", VehicleTestData.OWNER_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Vehicle not found with id: 404"));
    }

    @Test
    void exposesDriverReadAndMutationEndpoints() throws Exception {
        when(vehicleService.getVehicleByPlate(VehicleTestData.LICENSE_PLATE, VehicleTestData.OWNER_ID))
                .thenReturn(VehicleTestData.response());
        when(vehicleService.getActiveVehiclesByOwner(VehicleTestData.OWNER_ID))
                .thenReturn(List.of(VehicleTestData.response()));
        when(vehicleService.countVehiclesByOwner(VehicleTestData.OWNER_ID)).thenReturn(1L);
        when(vehicleService.updateVehicle(1L, VehicleTestData.updateRequest(), VehicleTestData.OWNER_ID))
                .thenReturn(VehicleTestData.response());
        when(vehicleService.markAsEV(1L, VehicleTestData.OWNER_ID)).thenReturn(VehicleTestData.response());
        doNothing().when(vehicleService).deleteVehicle(1L, VehicleTestData.OWNER_ID);

        mockMvc.perform(get("/api/v1/vehicles/plate/{plate}", VehicleTestData.LICENSE_PLATE)
                        .header("X-User-Id", VehicleTestData.OWNER_ID))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/vehicles/my")
                        .header("X-User-Id", VehicleTestData.OWNER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/v1/vehicles/my/count")
                        .header("X-User-Id", VehicleTestData.OWNER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));
        mockMvc.perform(put("/api/v1/vehicles/{id}", 1L)
                        .header("X-User-Id", VehicleTestData.OWNER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(VehicleTestData.updateRequest())))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/vehicles/{id}/ev", 1L)
                        .header("X-User-Id", VehicleTestData.OWNER_ID))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/vehicles/{id}", 1L)
                        .header("X-User-Id", VehicleTestData.OWNER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Vehicle deactivated successfully"));

        verify(vehicleService).deleteVehicle(1L, VehicleTestData.OWNER_ID);
    }

    @Test
    void exposesAdminAndInternalEndpoints() throws Exception {
        when(vehicleService.getVehiclesByOwner(VehicleTestData.OWNER_ID))
                .thenReturn(List.of(VehicleTestData.response()));
        when(vehicleService.getAllVehicles()).thenReturn(List.of(VehicleTestData.response()));
        when(vehicleService.getVehiclesByType(VehicleType.FOUR_WHEELER)).thenReturn(List.of(VehicleTestData.response()));
        when(vehicleService.getAllEVVehicles()).thenReturn(List.of(VehicleTestData.response()));
        when(vehicleService.getVehicleType(1L)).thenReturn("FOUR_WHEELER");
        when(vehicleService.isEVVehicle(1L)).thenReturn(true);

        mockMvc.perform(get("/api/v1/vehicles/owner/{ownerId}", VehicleTestData.OWNER_ID))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/vehicles/all"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/vehicles/type").param("vehicleType", "FOUR_WHEELER"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/vehicles/ev/all"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/vehicles/{id}/type", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleType").value("FOUR_WHEELER"));
        mockMvc.perform(get("/api/v1/vehicles/{id}/is-ev", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isEV").value(true));
    }
}
