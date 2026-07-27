package com.trade.api.service;

import com.trade.api.exception.BusinessException;
import com.trade.api.model.Transaction;
import com.trade.api.model.TransactionType;
import com.trade.api.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TradeServiceTest {

    @Mock
    private TransactionRepository repository;

    @InjectMocks
    private TradeService service;

    @Captor
    private ArgumentCaptor<Transaction> transactionCaptor;

    private final String ASSET = "PETR4";

    private Transaction buy(BigDecimal price, int qty) {
        Transaction t = new Transaction(ASSET, TransactionType.BUY, qty, price, BigDecimal.ZERO);
        t.setId((long) (Math.random() * 1000));
        t.setDate(LocalDateTime.now());
        return t;
    }

    @Nested
    class BuyTests {
        @Test
        void shouldRegisterBuyWithZeroTax() {
            when(repository.save(any())).thenAnswer(invocation -> {
                Transaction t = invocation.getArgument(0);
                t.setId(1L);
                return t;
            });

            Transaction result = service.registerBuy(ASSET, 10, new BigDecimal("25.50"));

            verify(repository).save(transactionCaptor.capture());
            Transaction saved = transactionCaptor.getValue();
            assertEquals(ASSET, saved.getAssetName());
            assertEquals(TransactionType.BUY, saved.getType());
            assertEquals(10, saved.getQuantity());
            assertEquals(0, new BigDecimal("25.50").compareTo(saved.getUnitPrice()));
            assertEquals(0, BigDecimal.ZERO.compareTo(saved.getTotalTax()));
            assertNotNull(result.getId());
        }
    }

    @Nested
    class SellTests {

        @BeforeEach
        void setUp() {
            lenient().when(repository.save(any())).thenAnswer(invocation -> {
                Transaction t = invocation.getArgument(0);
                t.setId(1L);
                return t;
            });
        }

        @Test
        void shouldApply20PercentTaxOnProfit() {
            Transaction buyTx = buy(new BigDecimal("10.00"), 10);
            when(repository.findByAssetNameAndTypeOrderByDateAsc(ASSET, TransactionType.BUY))
                    .thenReturn(List.of(buyTx));
            when(repository.findByAssetNameAndTypeOrderByDateAsc(ASSET, TransactionType.SELL))
                    .thenReturn(List.of());

            Transaction result = service.registerSell(ASSET, 5, new BigDecimal("20.00"));

            BigDecimal expectedTax = new BigDecimal("10.00");
            assertEquals(0, expectedTax.compareTo(result.getTotalTax()),
                    "Taxa deve ser 20% de (5*20 - 5*10) = 50 * 0.2 = 10");
        }

        @Test
        void shouldReturnZeroTaxOnLoss() {
            Transaction buyTx = buy(new BigDecimal("20.00"), 10);
            when(repository.findByAssetNameAndTypeOrderByDateAsc(ASSET, TransactionType.BUY))
                    .thenReturn(List.of(buyTx));
            when(repository.findByAssetNameAndTypeOrderByDateAsc(ASSET, TransactionType.SELL))
                    .thenReturn(List.of());

            Transaction result = service.registerSell(ASSET, 5, new BigDecimal("10.00"));

            assertEquals(0, BigDecimal.ZERO.compareTo(result.getTotalTax()),
                    "Taxa deve ser zero em caso de prejuízo");
        }

        @Test
        void shouldReturnZeroTaxOnBreakEven() {
            Transaction buyTx = buy(new BigDecimal("15.00"), 10);
            when(repository.findByAssetNameAndTypeOrderByDateAsc(ASSET, TransactionType.BUY))
                    .thenReturn(List.of(buyTx));
            when(repository.findByAssetNameAndTypeOrderByDateAsc(ASSET, TransactionType.SELL))
                    .thenReturn(List.of());

            Transaction result = service.registerSell(ASSET, 5, new BigDecimal("15.00"));

            assertEquals(0, BigDecimal.ZERO.compareTo(result.getTotalTax()),
                    "Taxa deve ser zero quando não há lucro");
        }

        @Test
        void shouldThrowWhenNoBuysExist() {
            when(repository.findByAssetNameAndTypeOrderByDateAsc(ASSET, TransactionType.BUY))
                    .thenReturn(List.of());
            when(repository.findByAssetNameAndTypeOrderByDateAsc(ASSET, TransactionType.SELL))
                    .thenReturn(List.of());

            assertThrows(BusinessException.class,
                    () -> service.registerSell(ASSET, 5, new BigDecimal("30.00")));
            verify(repository, never()).save(any());
        }

        @Test
        void shouldThrowWhenSellingMoreThanAvailable() {
            Transaction buyTx = buy(new BigDecimal("10.00"), 5);
            when(repository.findByAssetNameAndTypeOrderByDateAsc(ASSET, TransactionType.BUY))
                    .thenReturn(List.of(buyTx));
            when(repository.findByAssetNameAndTypeOrderByDateAsc(ASSET, TransactionType.SELL))
                    .thenReturn(List.of());

            assertThrows(BusinessException.class,
                    () -> service.registerSell(ASSET, 10, new BigDecimal("20.00")));
            verify(repository, never()).save(any());
        }

        @Test
        void shouldUseAveragePriceForMultipleBuys() {
            Transaction buy1 = buy(new BigDecimal("10.00"), 5);
            Transaction buy2 = buy(new BigDecimal("20.00"), 5);
            when(repository.findByAssetNameAndTypeOrderByDateAsc(ASSET, TransactionType.BUY))
                    .thenReturn(List.of(buy1, buy2));
            when(repository.findByAssetNameAndTypeOrderByDateAsc(ASSET, TransactionType.SELL))
                    .thenReturn(List.of());

            Transaction result = service.registerSell(ASSET, 4, new BigDecimal("25.00"));

            BigDecimal avgPrice = new BigDecimal("15.00");
            BigDecimal profit = BigDecimal.valueOf(4).multiply(new BigDecimal("25.00"))
                    .subtract(BigDecimal.valueOf(4).multiply(avgPrice));
            BigDecimal expectedTax = profit.multiply(new BigDecimal("0.20")).setScale(2, RoundingMode.HALF_UP);

            assertEquals(0, expectedTax.compareTo(result.getTotalTax()),
                    "Taxa deve usar preço médio (10*5 + 20*5)/10 = 15");
        }

        @Test
        void shouldDeductAlreadySoldQuantity() {
            Transaction buyTx = buy(new BigDecimal("10.00"), 10);
            Transaction soldTx = new Transaction(ASSET, TransactionType.SELL, 6, new BigDecimal("15.00"), BigDecimal.ZERO);
            when(repository.findByAssetNameAndTypeOrderByDateAsc(ASSET, TransactionType.BUY))
                    .thenReturn(List.of(buyTx));
            when(repository.findByAssetNameAndTypeOrderByDateAsc(ASSET, TransactionType.SELL))
                    .thenReturn(List.of(soldTx));

            Transaction result = service.registerSell(ASSET, 4, new BigDecimal("20.00"));

            BigDecimal expectedTax = new BigDecimal("8.00");
            assertEquals(0, expectedTax.compareTo(result.getTotalTax()),
                    "Sobra 4 ações: 4*20 - 4*10 = 40 * 0.2 = 8");
        }
    }

    @Nested
    class ListingTests {
        @Test
        void shouldListAllTransactions() {
            when(repository.findAllByOrderByDateDesc()).thenReturn(List.of(
                    buy(new BigDecimal("10.00"), 5)
            ));

            List<Transaction> result = service.listAll();

            assertEquals(1, result.size());
            verify(repository).findAllByOrderByDateDesc();
        }

        @Test
        void shouldListByAsset() {
            when(repository.findByAssetNameOrderByDateAsc(ASSET)).thenReturn(List.of(
                    buy(new BigDecimal("10.00"), 5)
            ));

            List<Transaction> result = service.listByAsset(ASSET);

            assertEquals(1, result.size());
            verify(repository).findByAssetNameOrderByDateAsc(ASSET);
        }
    }
}
