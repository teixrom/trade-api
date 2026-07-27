package com.trade.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trade.api.controller.dto.TransactionRequest;
import com.trade.api.exception.BusinessException;
import com.trade.api.model.Transaction;
import com.trade.api.model.TransactionType;
import com.trade.api.service.TradeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TradeController.class)
class TradeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TradeService service;

    private Transaction createTransaction(Long id, String asset, TransactionType type,
                                          int qty, BigDecimal price, BigDecimal tax) {
        Transaction t = new Transaction(asset, type, qty, price, tax);
        t.setId(id);
        t.setDate(LocalDateTime.now());
        return t;
    }

    @Test
    void shouldCreateBuyAndReturn201() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setAssetName("petr4");
        request.setQuantity(10);
        request.setUnitPrice(new BigDecimal("25.50"));

        Transaction mockTx = createTransaction(1L, "PETR4", TransactionType.BUY,
                10, new BigDecimal("25.50"), BigDecimal.ZERO);

        when(service.registerBuy(eq("PETR4"), eq(10), eq(new BigDecimal("25.50"))))
                .thenReturn(mockTx);

        mockMvc.perform(post("/api/trades/buy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.assetName").value("PETR4"))
                .andExpect(jsonPath("$.type").value("BUY"))
                .andExpect(jsonPath("$.quantity").value(10))
                .andExpect(jsonPath("$.unitPrice").value(25.50))
                .andExpect(jsonPath("$.totalTax").value(0))
                .andExpect(jsonPath("$.totalValue").value(255.0));
    }

    @Test
    void shouldCreateSellAndReturn200() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setAssetName("PETR4");
        request.setQuantity(5);
        request.setUnitPrice(new BigDecimal("30.00"));

        Transaction mockTx = createTransaction(2L, "PETR4", TransactionType.SELL,
                5, new BigDecimal("30.00"), new BigDecimal("10.00"));

        when(service.registerSell(eq("PETR4"), eq(5), eq(new BigDecimal("30.00"))))
                .thenReturn(mockTx);

        mockMvc.perform(post("/api/trades/sell")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.assetName").value("PETR4"))
                .andExpect(jsonPath("$.type").value("SELL"))
                .andExpect(jsonPath("$.totalTax").value(10.00));
    }

    @Test
    void shouldReturn400WhenAssetNameIsBlank() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setAssetName("");
        request.setQuantity(5);
        request.setUnitPrice(new BigDecimal("30.00"));

        mockMvc.perform(post("/api/trades/buy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn400WhenQuantityIsZero() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setAssetName("PETR4");
        request.setQuantity(0);
        request.setUnitPrice(new BigDecimal("30.00"));

        mockMvc.perform(post("/api/trades/buy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn400WhenUnitPriceIsZero() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setAssetName("PETR4");
        request.setQuantity(5);
        request.setUnitPrice(BigDecimal.ZERO);

        mockMvc.perform(post("/api/trades/buy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldListAllTransactions() throws Exception {
        Transaction tx1 = createTransaction(1L, "PETR4", TransactionType.BUY,
                10, new BigDecimal("10.00"), BigDecimal.ZERO);
        Transaction tx2 = createTransaction(2L, "PETR4", TransactionType.SELL,
                5, new BigDecimal("20.00"), new BigDecimal("10.00"));

        when(service.listAll()).thenReturn(List.of(tx2, tx1));

        mockMvc.perform(get("/api/trades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[1].id").value(1));
    }

    @Test
    void shouldListByAsset() throws Exception {
        Transaction tx = createTransaction(1L, "PETR4", TransactionType.BUY,
                10, new BigDecimal("10.00"), BigDecimal.ZERO);

        when(service.listByAsset("PETR4")).thenReturn(List.of(tx));

        mockMvc.perform(get("/api/trades/PETR4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].assetName").value("PETR4"));
    }

    @Test
    void shouldReturn400WhenBusinessExceptionThrown() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setAssetName("PETR4");
        request.setQuantity(5);
        request.setUnitPrice(new BigDecimal("30.00"));

        when(service.registerSell(eq("PETR4"), eq(5), eq(new BigDecimal("30.00"))))
                .thenThrow(new BusinessException("Saldo insuficiente"));

        mockMvc.perform(post("/api/trades/sell")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Saldo insuficiente"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void shouldConvertAssetNameToUpperCase() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setAssetName("petr4");
        request.setQuantity(10);
        request.setUnitPrice(new BigDecimal("25.50"));

        Transaction mockTx = createTransaction(1L, "PETR4", TransactionType.BUY,
                10, new BigDecimal("25.50"), BigDecimal.ZERO);

        when(service.registerBuy(eq("PETR4"), eq(10), eq(new BigDecimal("25.50"))))
                .thenReturn(mockTx);

        mockMvc.perform(post("/api/trades/buy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assetName").value("PETR4"));
    }
}
