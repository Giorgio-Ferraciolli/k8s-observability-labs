package com.gfcoin.shop.repository;

import com.gfcoin.shop.model.Transaction;
import com.gfcoin.shop.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByBuyerOrderByCreatedAtDesc(User buyer);

    List<Transaction> findBySellerOrderByCreatedAtDesc(User seller);

    @Query("select t from Transaction t where t.buyer = :user or t.seller = :user order by t.createdAt desc")
    List<Transaction> findAllInvolving(@Param("user") User user);
}
