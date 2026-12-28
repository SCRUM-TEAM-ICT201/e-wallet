package com.scrumteam.ewallet.repository;

import com.scrumteam.ewallet.model.Transaction;
import com.scrumteam.ewallet.web.TransactionView.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findBySenderIdOrReceiverIdOrderByCreatedAtDescIdDesc(Long senderId, Long receiverId);

    List<Transaction> findBySenderIdOrderByCreatedAtDescIdDesc(Long senderId);

    List<Transaction> findByReceiverIdAndTransactionTypeOrderByCreatedAtDescIdDesc(
            Long receiverId, TransactionType transactionType);

    List<Transaction> findByStatusAndCreatedAtBetweenOrderByCreatedAtDescIdDesc(
            Transaction.Status status, LocalDateTime start, LocalDateTime end);
}
