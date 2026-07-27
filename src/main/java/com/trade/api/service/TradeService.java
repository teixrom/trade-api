package com.trade.api.service;

import com.trade.api.exception.BusinessException;
import com.trade.api.model.Transaction;
import com.trade.api.model.TransactionType;
import com.trade.api.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class TradeService {

    private static final BigDecimal TAX_RATE = new BigDecimal("0.20");
    private static final Logger log = LoggerFactory.getLogger(TradeService.class);

    private final TransactionRepository repository;

    public TradeService(TransactionRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Transaction registerBuy(String assetName, Integer quantity, BigDecimal unitPrice) {
        Transaction transaction = new Transaction(assetName, TransactionType.BUY, quantity, unitPrice, BigDecimal.ZERO);
        Transaction saved = repository.save(transaction);
        log.info("Compra registrada: {} {} x {} @ {}", quantity, assetName, unitPrice, saved.getId());
        return saved;
    }

    @Transactional
    public Transaction registerSell(String assetName, Integer quantity, BigDecimal unitPrice) {
        validateSell(assetName, quantity);
        BigDecimal tax = calculateTax(assetName, quantity, unitPrice);
        Transaction transaction = new Transaction(assetName, TransactionType.SELL, quantity, unitPrice, tax);
        Transaction saved = repository.save(transaction);
        log.info("Venda registrada: {} {} x {} @ {}, taxa: {}", quantity, assetName, unitPrice, tax, saved.getId());
        return saved;
    }

    private void validateSell(String assetName, Integer sellQuantity) {
        List<Transaction> buys = repository.findByAssetNameAndTypeOrderByDateAsc(assetName, TransactionType.BUY);
        List<Transaction> sells = repository.findByAssetNameAndTypeOrderByDateAsc(assetName, TransactionType.SELL);

        int totalBought = buys.stream().mapToInt(Transaction::getQuantity).sum();
        int totalSold = sells.stream().mapToInt(Transaction::getQuantity).sum();
        int available = totalBought - totalSold;

        if (available <= 0) {
            throw new BusinessException(
                    "Não há saldo disponível de " + assetName + " para venda. Disponível: 0");
        }
        if (sellQuantity > available) {
            throw new BusinessException(
                    "Saldo insuficiente de " + assetName + ". Disponível: " + available + ", solicitado: " + sellQuantity);
        }
    }

    private BigDecimal calculateTax(String assetName, Integer sellQuantity, BigDecimal sellUnitPrice) {
        List<Transaction> buys = repository.findByAssetNameAndTypeOrderByDateAsc(assetName, TransactionType.BUY);
        List<Transaction> sells = repository.findByAssetNameAndTypeOrderByDateAsc(assetName, TransactionType.SELL);

        int totalBought = buys.stream().mapToInt(Transaction::getQuantity).sum();
        int totalSold = sells.stream().mapToInt(Transaction::getQuantity).sum();
        int availableQuantity = totalBought - totalSold;

        if (availableQuantity <= 0) {
            return BigDecimal.ZERO;
        }

        int usedQuantity = Math.min(sellQuantity, availableQuantity);

        BigDecimal totalCost = BigDecimal.ZERO;
        for (Transaction buy : buys) {
            totalCost = totalCost.add(buy.getUnitPrice().multiply(BigDecimal.valueOf(buy.getQuantity())));
        }
        BigDecimal avgBuyPrice = totalCost.divide(BigDecimal.valueOf(totalBought), 2, RoundingMode.HALF_UP);

        BigDecimal totalSaleValue = sellUnitPrice.multiply(BigDecimal.valueOf(usedQuantity));
        BigDecimal totalPurchaseCost = avgBuyPrice.multiply(BigDecimal.valueOf(usedQuantity));
        BigDecimal profit = totalSaleValue.subtract(totalPurchaseCost);

        if (profit.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        return profit.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
    }

    public List<Transaction> listAll() {
        return repository.findAllByOrderByDateDesc();
    }

    public List<Transaction> listByAsset(String assetName) {
        return repository.findByAssetNameOrderByDateAsc(assetName);
    }
}
