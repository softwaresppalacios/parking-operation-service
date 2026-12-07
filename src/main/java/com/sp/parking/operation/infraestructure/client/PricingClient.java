package com.sp.parking.operation.infraestructure.client;

import com.sp.parking.operation.domain.model.ParkingTicket;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

/** Tarifa de un ticket segun pricing-service: el valor a cobrar lo decide el servidor, no el navegador. */
@Component
public class PricingClient {
  private static final String UNAVAILABLE = "No se pudo calcular la tarifa del vehículo; intenta de nuevo";
  private final RestClient restClient;

  public PricingClient(RestClient.Builder restClientBuilder, @Value("${services.pricing.base-url}") String baseUrl) {
    this.restClient = restClientBuilder.baseUrl(baseUrl).build();
  }

  public BigDecimal amountDue(UUID tenantId, ParkingTicket ticket) {
    PricingResult result;
    try {
      result = restClient.post()
        .uri("/pricing/calculate")
        .headers(headers -> ServiceCalls.userHeaders(headers, tenantId))
        .contentType(MediaType.APPLICATION_JSON)
        .body(new PricingRequest(ticket.getUuid(), ticket.getVehicleType() == null ? "CAR" : ticket.getVehicleType(), ticket.getCheckedInAt(), false))
        .retrieve()
        .body(PricingResult.class);
    } catch (HttpClientErrorException ex) {
      throw new ResponseStatusException(ex.getStatusCode(), ServiceCalls.message(ex, UNAVAILABLE));
    } catch (RestClientException ex) {
      throw new ResponseStatusException(SERVICE_UNAVAILABLE, UNAVAILABLE);
    }
    if (result == null || result.total() == null) throw new ResponseStatusException(SERVICE_UNAVAILABLE, UNAVAILABLE);
    return result.total().max(BigDecimal.ZERO);
  }

  /** Tipo de vehiculo del catalogo del parqueadero: CAR = espacios de carro y llaves; MOTORCYCLE = espacios de moto y cascos. */
  public record VehicleTypeInfo(String code, String displayName, String category, boolean requiresPlate) {
    public boolean motorcycleLike() { return "MOTORCYCLE".equals(category); }
    /** Cascos que puede dejar: la bicicleta uno, las motos (y tipos "como moto") hasta dos. */
    public int maxHelmets() { return "BICYCLE".equals(code) ? 1 : 2; }
  }

  private static final Map<String, String> BASE_CATEGORIES = Map.of("CAR", "CAR", "HEAVY", "CAR", "MOTORCYCLE", "MOTORCYCLE", "BICYCLE", "MOTORCYCLE");

  /**
   * Busca un tipo de vehiculo activo en el catalogo de pricing-service. Si ese servicio no responde,
   * los 4 tipos basicos siguen funcionando con su categoria conocida; los tipos agregados no.
   */
  public VehicleTypeInfo vehicleType(UUID tenantId, String code) {
    String normalized = code == null || code.isBlank() ? "CAR" : code.trim().toUpperCase();
    Catalog catalog;
    try {
      catalog = restClient.get()
        .uri("/pricing/rules")
        .headers(headers -> ServiceCalls.userHeaders(headers, tenantId))
        .retrieve()
        .body(Catalog.class);
    } catch (RestClientException ex) {
      if (BASE_CATEGORIES.containsKey(normalized)) return new VehicleTypeInfo(normalized, normalized, BASE_CATEGORIES.get(normalized), !"BICYCLE".equals(normalized));
      throw new ResponseStatusException(SERVICE_UNAVAILABLE, "No se pudo consultar el tipo de vehículo; intenta de nuevo");
    }
    return (catalog == null || catalog.rules() == null ? List.<CatalogRule>of() : catalog.rules()).stream()
      .filter(rule -> normalized.equalsIgnoreCase(rule.vehicleType()))
      .findFirst()
      .map(rule -> new VehicleTypeInfo(normalized, rule.displayName(),
        rule.category() != null ? rule.category() : BASE_CATEGORIES.getOrDefault(normalized, "CAR"),
        rule.requiresPlate() != null ? rule.requiresPlate() : !"BICYCLE".equals(normalized)))
      .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Ese tipo de vehículo no existe o fue eliminado en Configuración"));
  }

  record Catalog(List<CatalogRule> rules) {}
  record CatalogRule(String vehicleType, String displayName, String category, Boolean requiresPlate) {}
  record PricingRequest(UUID ticketUuid, String vehicleType, Instant checkedInAt, boolean lostTicket) {}
  record PricingResult(BigDecimal total) {}
}
