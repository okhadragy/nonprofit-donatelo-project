package com.example.nonprofit.repositories;

import com.example.nonprofit.models.payments.Transaction;
import com.example.nonprofit.models.payments.TransactionStatus;
import com.example.nonprofit.models.payments.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByDonationIdAndTypeOrderByCreatedAtDesc(Long donationId, TransactionType type);
    List<Transaction> findAllByTypeOrderByCreatedAtDesc(TransactionType type);
    List<Transaction> findByOriginalTransactionIdAndTypeOrderByCreatedAtDesc(Long originalTransactionId,
            TransactionType type);
    boolean existsByOriginalTransactionIdAndTypeAndStatusIn(Long originalTransactionId, TransactionType type,
            Collection<TransactionStatus> statuses);
    void deleteByOriginalTransactionIdAndType(Long originalTransactionId, TransactionType type);
    void deleteByDonationIdAndType(Long donationId, TransactionType type);
    long countByDonationIdAndTypeAndStatusAndIdNot(Long donationId, TransactionType type,
            TransactionStatus status, Long id);
}
