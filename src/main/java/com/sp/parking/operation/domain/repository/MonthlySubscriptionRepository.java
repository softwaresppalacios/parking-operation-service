package com.sp.parking.operation.domain.repository;

import com.sp.parking.operation.domain.model.MonthlySubscription;
import java.time.LocalDate;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MonthlySubscriptionRepository extends JpaRepository<MonthlySubscription, Long> {
  List<MonthlySubscription> findByTenantIdOrderByPaidAtDesc(UUID tenantId);
  Optional<MonthlySubscription> findFirstByTenantIdAndPlateIgnoreCaseAndActiveTrueOrderByExpiresAtDesc(UUID tenantId, String plate);
  Optional<MonthlySubscription> findByTenantIdAndUuid(UUID tenantId, UUID uuid);
  /** Mensualidad activa (no cancelada) cuya vigencia cubre la fecha dada. */
  Optional<MonthlySubscription> findFirstByTenantIdAndPlateIgnoreCaseAndActiveTrueAndExpiresAtGreaterThanEqualOrderByExpiresAtDesc(UUID tenantId, String plate, LocalDate date);
  /** Mensualidad vigente de un vehiculo sin placa: se identifica por la cedula del cliente y el tipo. */
  Optional<MonthlySubscription> findFirstByTenantIdAndCustomerDocumentAndVehicleTypeIgnoreCaseAndPlateIsNullAndActiveTrueAndExpiresAtGreaterThanEqualOrderByExpiresAtDesc(UUID tenantId, String customerDocument, String vehicleType, LocalDate date);
  /** Mensualidades no canceladas que vencen entre las dos fechas, de todos los parqueaderos. */
  List<MonthlySubscription> findByActiveTrueAndExpiresAtBetweenOrderByExpiresAt(LocalDate from, LocalDate to);
  /** Mensualidades vigentes de un tipo de vehiculo (para no eliminar un tipo en uso). */
  long countByTenantIdAndVehicleTypeIgnoreCaseAndActiveTrueAndExpiresAtGreaterThanEqual(UUID tenantId, String vehicleType, LocalDate date);
}
