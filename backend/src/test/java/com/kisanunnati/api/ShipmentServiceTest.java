package com.kisanunnati.api;

import com.kisanunnati.api.dto.ShipmentDTO;
import com.kisanunnati.api.entity.Shipment;
import com.kisanunnati.api.entity.TransportJob;
import com.kisanunnati.api.repository.ShipmentRepository;
import com.kisanunnati.api.repository.TransportJobRepository;
import com.kisanunnati.api.service.impl.ShipmentServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ShipmentServiceTest {

    @Mock
    private ShipmentRepository shipmentRepository;

    @Mock
    private TransportJobRepository transportJobRepository;

    @InjectMocks
    private ShipmentServiceImpl shipmentService;

    @Test
    @DisplayName("Mark delivered should transition shipment to DELIVERED and set actual delivery date")
    void testMarkDelivered() {
        TransportJob job = TransportJob.builder().id(10L).status(TransportJob.JobStatus.PICKED_UP).build();
        Shipment shipment = Shipment.builder()
                .id(1L)
                .transportJob(job)
                .referenceNumber("SHP-2026-0001")
                .status(Shipment.ShipmentStatus.IN_TRANSIT)
                .destination("Delhi")
                .origin("Ludhiana")
                .dispatchDate(LocalDate.now().minusDays(1))
                .expectedDelivery(LocalDate.now())
                .quantity(new BigDecimal("100"))
                .build();

        when(shipmentRepository.findById(1L)).thenReturn(Optional.of(shipment));
        when(shipmentRepository.save(any(Shipment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShipmentDTO result = shipmentService.markDelivered(1L);

        assertNotNull(result);
        assertEquals("DELIVERED", result.getStatus());
        assertEquals(LocalDate.now(), result.getActualDelivery());
        verify(transportJobRepository).save(job);
        assertEquals(TransportJob.JobStatus.DELIVERED, job.getStatus());
    }

    @Test
    @DisplayName("Update GPS Telemetry should log waypoint and update coordinates")
    void testUpdateGpsTelemetry() {
        Shipment shipment = Shipment.builder()
                .id(2L)
                .referenceNumber("SHP-2026-0002")
                .status(Shipment.ShipmentStatus.IN_TRANSIT)
                .origin("Nashik")
                .destination("Mumbai")
                .dispatchDate(LocalDate.now())
                .expectedDelivery(LocalDate.now().plusDays(1))
                .quantity(new BigDecimal("50"))
                .build();

        when(shipmentRepository.findById(2L)).thenReturn(Optional.of(shipment));
        when(shipmentRepository.save(any(Shipment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BigDecimal lat = new BigDecimal("19.5000");
        BigDecimal lng = new BigDecimal("73.2000");
        BigDecimal hours = new BigDecimal("2.5");

        ShipmentDTO result = shipmentService.updateGpsTelemetry(2L, lat, lng, hours);

        assertNotNull(result);
        assertEquals(lat, result.getCurrentLat());
        assertEquals(lng, result.getCurrentLng());
        assertEquals(hours, result.getEstimatedHoursRemaining());
    }
}
