package com.sp.parking.operation.infraestructure.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

/**
 * Descuenta del saldo de entradas del parqueadero (subscription-service, modelo de recargas):
 * 1 entrada por cada vehiculo que entra (sin importar el tiempo que se quede) y las entradas que fije el super administrador por cada mes de mensualidad.
 *
 * Se llama dentro de la transaccion de la entrada o de la mensualidad: si el parqueadero no tiene saldo
 * (y el control esta activado) la operacion se revierte con el mensaje para el usuario.
 * Si subscription-service no responde: la entrada de un vehiculo sigue (una caida nuestra no debe frenar la porteria),
 * pero la venta o renovacion de una mensualidad se rechaza (no se puede verificar el saldo y puede esperar).
 */
@Component
public class SubscriptionClient {
  private static final Logger log = LoggerFactory.getLogger(SubscriptionClient.class);
  private final RestClient restClient;

  public SubscriptionClient(RestClient.Builder restClientBuilder, @Value("${services.subscription.base-url}") String baseUrl) {
    this.restClient = restClientBuilder.baseUrl(baseUrl).build();
  }

  /** Entrada de un vehiculo sin mensualidad. reference = uuid del ticket (un reintento no descuenta dos veces). */
  public void consumeEntry(UUID tenantId, UUID ticketUuid, String plate) {
    call(tenantId, "/subscription/consume", new ConsumeRequest("ticket:" + ticketUuid, plate), "entrada " + plate, true);
  }

  /** Venta o renovacion de una mensualidad por la cantidad de meses indicada. */
  public void chargeMonthly(UUID tenantId, int months, String reference, String plate) {
    call(tenantId, "/subscription/monthly-charge", new MonthlyChargeRequest(months, reference, plate), "mensualidad " + plate, false);
  }

  private void call(UUID tenantId, String path, Object body, String what, boolean allowIfUnavailable) {
    ConsumeResponse response;
    try {
      response = restClient.post()
        .uri(path)
        .headers(headers -> ServiceCalls.userHeaders(headers, tenantId))
        .contentType(MediaType.APPLICATION_JSON)
        .body(body)
        .retrieve()
        .body(ConsumeResponse.class);
    } catch (HttpClientErrorException ex) {
      throw new ResponseStatusException(ex.getStatusCode(), ServiceCalls.message(ex, "No se pudo descontar del saldo de entradas"));
    } catch (RestClientException ex) {
      if (!allowIfUnavailable) {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo verificar el saldo de entradas del parqueadero; intenta de nuevo en un momento");
      }
      log.warn("subscription-service no respondio; {} del parqueadero {} registrada sin descontar saldo: {}", what, tenantId, ex.getMessage());
      return;
    }
    if (response != null && !response.allowed()) {
      throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, response.message() == null
        ? "El parqueadero no tiene saldo de entradas suficiente. El propietario debe hacer una recarga"
        : response.message());
    }
  }

  record ConsumeRequest(String reference, String plate) {}

  record MonthlyChargeRequest(int months, String reference, String plate) {}

  record ConsumeResponse(boolean allowed, String mode, int entryCredits, int charged, String message) {}
}
