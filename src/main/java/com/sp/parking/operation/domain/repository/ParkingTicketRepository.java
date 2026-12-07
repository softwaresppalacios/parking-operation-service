package com.sp.parking.operation.domain.repository;

import com.sp.parking.operation.domain.model.*;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParkingTicketRepository extends JpaRepository<ParkingTicket, Long> {
  List<ParkingTicket> findTop25ByTenantIdOrderByCheckedInAtDesc(UUID tenantId);
  List<ParkingTicket> findByTenantIdAndStatusOrderByCheckedInAtDesc(UUID tenantId, TicketStatus status);
  Optional<ParkingTicket> findByTenantIdAndUuid(UUID tenantId, UUID uuid);
  Optional<ParkingTicket> findFirstByTenantIdAndPlateIgnoreCaseAndStatus(UUID tenantId, String plate, TicketStatus status);
  /** Vehiculos adentro registrados con esa cedula (busqueda de vehiculos sin placa). */
  List<ParkingTicket> findByTenantIdAndDriverDocumentAndStatusOrderByCheckedInAtDesc(UUID tenantId, String driverDocument, TicketStatus status);
  /** Vehiculo sin placa de ese tipo y esa cedula que sigue adentro. */
  Optional<ParkingTicket> findFirstByTenantIdAndDriverDocumentAndVehicleTypeIgnoreCaseAndPlateIsNullAndStatus(UUID tenantId, String driverDocument, String vehicleType, TicketStatus status);
  long countByTenantIdAndStatus(UUID tenantId, TicketStatus status);
  /** Vehiculos de un tipo que siguen adentro (para no eliminar un tipo en uso). */
  long countByTenantIdAndVehicleTypeIgnoreCaseAndStatus(UUID tenantId, String vehicleType, TicketStatus status);
  List<ParkingTicket> findByTenantIdAndCheckedInAtGreaterThanEqualAndCheckedInAtLessThanOrderByCheckedInAtDesc(UUID tenantId, Instant from, Instant to);
}

