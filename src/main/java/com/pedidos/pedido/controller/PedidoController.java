package com.pedidos.pedido.controller;

import com.pedidos.pedido.controller.json.PedidoJson;
import com.pedidos.pedido.domain.Pedido;
import com.pedidos.pedido.exception.SystemBaseException;
import com.pedidos.pedido.usecase.ProcessarPedidoUsecase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pedidos")
@CrossOrigin(origins = "*")
@Tag(name = "Pedido", description = "API para gerenciamento de pedidos")
@RequiredArgsConstructor
public class PedidoController {

    private final ProcessarPedidoUsecase processarPedidoUsecase;

    @Operation(summary = "Buscar pedido por ID")
    @ApiResponse(responseCode = "200", description = "Pedido encontrado")
    @GetMapping("/{id}")
    public ResponseEntity<?> buscarPedidoPorId(
            @Parameter(description = "ID do pedido")
            @PathVariable Long id) {
        try {
            Pedido pedido = processarPedidoUsecase.buscarPedidoPorId(id);
            PedidoJson response = PedidoJson.fromDomain(pedido);
            return ResponseEntity.ok(response);

        } catch (SystemBaseException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new ErrorResponse("Erro interno do servidor"));
        }
    }

    @Operation(summary = "Buscar pedidos por cliente")
    @GetMapping("/cliente/{clienteId}")
    public ResponseEntity<?> buscarPedidosPorCliente(
            @Parameter(description = "ID do cliente")
            @PathVariable Long clienteId) {
        try {
            List<Pedido> pedidos = processarPedidoUsecase.buscarPedidosPorCliente(clienteId);
            List<PedidoJson> response = pedidos.stream()
                    .map(PedidoJson::fromDomain)
                    .toList();
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new ErrorResponse("Erro interno do servidor"));
        }
    }

    @Operation(summary = "Buscar pedidos por status")
    @GetMapping("/status/{status}")
    public ResponseEntity<?> buscarPedidosPorStatus(
            @Parameter(description = "Status do pedido")
            @PathVariable String status) {
        try {
            Pedido.StatusPedido statusEnum = Pedido.StatusPedido.valueOf(status.toUpperCase());
            List<Pedido> pedidos = processarPedidoUsecase.buscarPedidosPorStatus(statusEnum);
            List<PedidoJson> response = pedidos.stream()
                    .map(PedidoJson::fromDomain)
                    .toList();
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse("Status inválido: " + status));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new ErrorResponse("Erro interno do servidor"));
        }
    }

    @Operation(summary = "Reprocessar pedido")
    @PostMapping("/{id}/reprocessar")
    public ResponseEntity<?> reprocessarPedido(
            @Parameter(description = "ID do pedido")
            @PathVariable Long id) {
        try {
            processarPedidoUsecase.processarPedido(id);
            return ResponseEntity.ok(new SuccessResponse("Pedido enviado para reprocessamento"));

        } catch (SystemBaseException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new ErrorResponse("Erro interno do servidor"));
        }
    }

    // Response classes
    public record ErrorResponse(String message, long timestamp) {
        public ErrorResponse(String message) {
            this(message, System.currentTimeMillis());
        }
    }

    public record SuccessResponse(String message, long timestamp) {
        public SuccessResponse(String message) {
            this(message, System.currentTimeMillis());
        }
    }
}