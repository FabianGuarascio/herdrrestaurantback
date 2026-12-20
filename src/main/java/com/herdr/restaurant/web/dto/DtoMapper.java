package com.herdr.restaurant.web.dto;

import com.herdr.restaurant.domain.Comanda;
import com.herdr.restaurant.domain.ComandaItem;
import com.herdr.restaurant.domain.Mesa;
import com.herdr.restaurant.domain.MovimientoStock;
import com.herdr.restaurant.domain.Producto;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Mapeo entidad -> DTO. Los controllers nunca devuelven entidades JPA.
 * Los montos se exponen como numero JSON y las fechas en ISO-8601 UTC.
 */
public final class DtoMapper {

    private DtoMapper() {
    }

    private static double monto(BigDecimal valor) {
        return valor == null ? 0d : valor.doubleValue();
    }

    public static MesaResponse toMesaResponse(Mesa mesa, Long comandaAbiertaId) {
        return new MesaResponse(
                mesa.getId(),
                mesa.getNumero(),
                mesa.getCapacidad(),
                mesa.getEstado().name(),
                mesa.getComensales(),
                comandaAbiertaId);
    }

    public static ProductoResponse toProductoResponse(Producto producto) {
        return new ProductoResponse(
                producto.getId(),
                producto.getNombre(),
                producto.getCategoria().name(),
                monto(producto.getPrecio()),
                producto.getStock());
    }

    public static MovimientoStockResponse toMovimientoResponse(MovimientoStock movimiento) {
        return new MovimientoStockResponse(
                movimiento.getId(),
                movimiento.getProducto().getId(),
                movimiento.getProducto().getNombre(),
                movimiento.getTipo().name(),
                movimiento.getCantidad(),
                movimiento.getStockResultante(),
                fecha(movimiento.getFecha()));
    }

    public static ComandaItemResponse toItemResponse(ComandaItem item) {
        return new ComandaItemResponse(
                item.getId(),
                item.getProducto().getId(),
                item.getProducto().getNombre(),
                monto(item.getPrecioUnitario()),
                item.getCantidad(),
                monto(item.getSubtotal()));
    }

    public static ComandaResponse toComandaResponse(Comanda comanda) {
        List<ComandaItemResponse> items = comanda.getItems().stream()
                .map(DtoMapper::toItemResponse)
                .toList();
        return new ComandaResponse(
                comanda.getId(),
                comanda.getMesa().getId(),
                comanda.getEstado().name(),
                items,
                monto(comanda.getTotal()),
                fecha(comanda.getCreadaEn()));
    }

    private static String fecha(Instant instante) {
        return DateTimeFormatter.ISO_INSTANT.format(instante.truncatedTo(ChronoUnit.SECONDS));
    }
}
