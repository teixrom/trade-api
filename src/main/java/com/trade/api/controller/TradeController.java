package com.trade.api.controller;

import com.trade.api.controller.dto.TransactionRequest;
import com.trade.api.controller.dto.TransactionResponse;
import com.trade.api.model.Transaction;
import com.trade.api.service.TradeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trades")
public class TradeController {

    private final TradeService service;

    public TradeController(TradeService service) {
        this.service = service;
    }

    @PostMapping("/buy")
    public ResponseEntity<TransactionResponse> buy(@Valid @RequestBody TransactionRequest request) {
        Transaction tx = service.registerBuy(
                request.getAssetName().toUpperCase(),
                request.getQuantity(),
                request.getUnitPrice()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(TransactionResponse.fromEntity(tx));
    }

    @PostMapping("/sell")
    public ResponseEntity<TransactionResponse> sell(@Valid @RequestBody TransactionRequest request) {
        Transaction tx = service.registerSell(
                request.getAssetName().toUpperCase(),
                request.getQuantity(),
                request.getUnitPrice()
        );
        return ResponseEntity.ok(TransactionResponse.fromEntity(tx));
    }

    @GetMapping
    public ResponseEntity<List<TransactionResponse>> listAll() {
        List<TransactionResponse> response = service.listAll()
                .stream()
                .map(TransactionResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{assetName}")
    public ResponseEntity<List<TransactionResponse>> listByAsset(@PathVariable String assetName) {
        List<TransactionResponse> response = service.listByAsset(assetName.toUpperCase())
                .stream()
                .map(TransactionResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(response);
    }
}
