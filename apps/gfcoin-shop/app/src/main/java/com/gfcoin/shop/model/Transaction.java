package com.gfcoin.shop.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

/** Registro de uma compra: GFCoin sai do comprador e vai para o vendedor. */
@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "buyer_id")
    private User buyer;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "seller_id")
    private User seller;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected Transaction() {
    }

    public Transaction(Product product, User buyer, User seller, BigDecimal amount) {
        this.product = product;
        this.buyer = buyer;
        this.seller = seller;
        this.amount = amount;
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public User getBuyer() { return buyer; }
    public User getSeller() { return seller; }
    public BigDecimal getAmount() { return amount; }
    public Instant getCreatedAt() { return createdAt; }
}
