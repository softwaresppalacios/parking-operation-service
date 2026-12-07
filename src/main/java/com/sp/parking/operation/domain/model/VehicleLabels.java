package com.sp.parking.operation.domain.model;

/**
 * Identificacion de un vehiculo para mostrar, auditar y cobrar: la placa, o la cedula del dueño
 * cuando el tipo de vehiculo no tiene placa (bicicletas, patinetas...).
 */
public final class VehicleLabels {
  private VehicleLabels() {}

  public static String label(String plate, String document) {
    if (plate != null && !plate.isBlank()) return plate;
    return document == null || document.isBlank() ? "Sin placa" : "Sin placa · CC " + document;
  }

  /** Clave fija de un vehiculo para referencias (cobro de saldo, idempotencia): placa o "CC" + cedula, maximo 20 caracteres. */
  public static String key(String plate, String document) {
    if (plate != null && !plate.isBlank()) return plate;
    String key = "CC" + (document == null ? "" : document);
    return key.length() > 20 ? key.substring(0, 20) : key;
  }

  /** Cedula sin puntos, espacios ni guiones: 1.234.567 -> 1234567. */
  public static String normalizeDocument(String document) {
    if (document == null) return null;
    String clean = document.trim().toUpperCase().replaceAll("[^A-Z0-9]", "");
    return clean.isEmpty() ? null : clean;
  }
}
