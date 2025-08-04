package com.pedidos.pedido.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pedidos.pedido.domain.Pedido;
import com.pedidos.pedido.exception.PedidoNaoEncontradoException;
import com.pedidos.pedido.usecase.ProcessarPedidoUsecase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PedidoControllerTest {

    @Mock
    private ProcessarPedidoUsecase processarPedidoUsecase;

    @InjectMocks
    private PedidoController controller;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
    }

    @Test
    @DisplayName("Deve buscar pedido por ID com sucesso")
    void deveBuscarPedidoPorIdComSucesso() throws Exception {
        // Arrange
        Pedido pedidoMock = criarPedidoMock();
        when(processarPedidoUsecase.buscarPedidoPorId(1L)).thenReturn(pedidoMock);

        // Act & Assert
        mockMvc.perform(get("/api/pedidos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.clienteId").value(1L))
                .andExpect(jsonPath("$.status").value("FECHADO_COM_SUCESSO"))
                .andExpect(jsonPath("$.valorTotal").value(100.00));

        verify(processarPedidoUsecase).buscarPedidoPorId(1L);
    }

    @Test
    @DisplayName("Deve retornar not found quando pedido não existir")
    void deveRetornarNotFoundQuandoPedidoNaoExistir() throws Exception {
        // Arrange
        when(processarPedidoUsecase.buscarPedidoPorId(999L))
                .thenThrow(new PedidoNaoEncontradoException("Pedido não encontrado: 999"));

        // Act & Assert
        mockMvc.perform(get("/api/pedidos/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Pedido não encontrado: 999"));

        verify(processarPedidoUsecase).buscarPedidoPorId(999L);
    }

    @Test
    @DisplayName("Deve buscar pedidos por cliente")
    void deveBuscarPedidosPorCliente() throws Exception {
        // Arrange
        List<Pedido> pedidos = Arrays.asList(criarPedidoMock());
        when(processarPedidoUsecase.buscarPedidosPorCliente(1L)).thenReturn(pedidos);

        // Act & Assert
        mockMvc.perform(get("/api/pedidos/cliente/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].clienteId").value(1L));

        verify(processarPedidoUsecase).buscarPedidosPorCliente(1L);
    }

    @Test
    @DisplayName("Deve buscar pedidos por status")
    void deveBuscarPedidosPorStatus() throws Exception {
        // Arrange
        List<Pedido> pedidos = Arrays.asList(criarPedidoMock());
        when(processarPedidoUsecase.buscarPedidosPorStatus(Pedido.StatusPedido.FECHADO_COM_SUCESSO))
                .thenReturn(pedidos);

        // Act & Assert
        mockMvc.perform(get("/api/pedidos/status/FECHADO_COM_SUCESSO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("FECHADO_COM_SUCESSO"));

        verify(processarPedidoUsecase).buscarPedidosPorStatus(Pedido.StatusPedido.FECHADO_COM_SUCESSO);
    }

    @Test
    @DisplayName("Deve reprocessar pedido")
    void deveReprocessarPedido() throws Exception {
        // Arrange
        doNothing().when(processarPedidoUsecase).processarPedido(1L);

        // Act & Assert
        mockMvc.perform(post("/api/pedidos/1/reprocessar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Pedido enviado para reprocessamento"));

        verify(processarPedidoUsecase).processarPedido(1L);
    }

    @Test
    @DisplayName("Deve retornar bad request para status inválido")
    void deveRetornarBadRequestParaStatusInvalido() throws Exception {
        // Act & Assert
        mockMvc.perform(get("/api/pedidos/status/STATUS_INVALIDO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Status inválido: STATUS_INVALIDO"));

        verify(processarPedidoUsecase, never()).buscarPedidosPorStatus(any());
    }

    private Pedido criarPedidoMock() {
        List<Pedido.ItemPedido> itens = Arrays.asList(
                new Pedido.ItemPedido("PROD001", 2, new BigDecimal("50.00"))
        );

        Pedido pedido = new Pedido("receiver123", 1L, itens, new BigDecimal("100.00"));
        pedido.setId(1L);
        pedido.atualizarStatus(Pedido.StatusPedido.FECHADO_COM_SUCESSO);
        pedido.setCreatedAt(LocalDateTime.now());
        pedido.setUpdatedAt(LocalDateTime.now());

        return pedido;
    }
}