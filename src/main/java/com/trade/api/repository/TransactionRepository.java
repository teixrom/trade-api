package com.trade.api.repository;

import com.trade.api.model.Transaction;
import com.trade.api.model.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByAssetNameAndTypeOrderByDateAsc(String assetName, TransactionType type);

    List<Transaction> findByAssetNameOrderByDateAsc(String assetName);

    List<Transaction> findAllByOrderByDateDesc();
}
