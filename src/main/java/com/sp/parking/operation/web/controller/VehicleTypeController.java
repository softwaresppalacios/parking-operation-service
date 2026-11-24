package com.sp.parking.operation.web.controller;

import com.sp.parking.operation.domain.model.TicketStatus;
import com.sp.parking.operation.domain.repository.MonthlySubscriptionRepository;
import com.sp.parking.operation.domain.repository.ParkingTicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

/** Uso de un tipo de vehiculo: lo consulta pricing-service antes de eliminarlo del catalogo. */
@RestController
@RequestMapping("/api/vehicle-types")
@RequiredArgsConstructor
public class VehicleTypeController {
  private final ParkingTicketRepository ticketRepository;
  private final MonthlySubscriptionRepository monthlyRepository;

  public record VehicleTypeUsage(long vehiclesInside, long activeMonthly) {}

  @GetMapping("/{vehicleType}/usage")
  public VehicleTypeUsage usage(@RequestHeader("X-Tenant-Id") UUID tenantId, @PathVariable("vehicleType") String vehicleType) {
    String code = vehicleType.trim().toUpperCase();
    LocalDate today = LocalDate.now(ZoneId.of("America/Bogota"));
    return new VehicleTypeUsage(
      ticketRepository.countByTenantIdAndVehicleTypeIgnoreCaseAndStatus(tenantId, code, TicketStatus.ACTIVE),
      monthlyRepository.countByTenantIdAndVehicleTypeIgnoreCaseAndActiveTrueAndExpiresAtGreaterThanEqual(tenantId, code, today)
    );
  }
}
