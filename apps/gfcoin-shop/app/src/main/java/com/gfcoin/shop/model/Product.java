package com.gfcoin.shop.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 2000)
    private String description;

    /** Preço em GFCoin. */
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    /** Quantidade disponível em estoque. */
    @Column(nullable = false)
    private int stock;

    /** Nome do arquivo da foto dentro do diretório de uploads. */
    @Column(nullable = false)
    private String imageFilename;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "seller_id")
    private User seller;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected Product() {
    }

    public Product(String name, String description, BigDecimal price, int stock, String imageFilename, User seller) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.stock = stock;
        this.imageFilename = imageFilename;
        this.seller = seller;
    }

    public void decrementStock() {
        if (stock <= 0) {
            throw new IllegalStateException("Produto esgotado.");
        }
        stock--;
    }

    public boolean isAvailable() {
        return stock > 0;
    }

    public String getImageUrl() {
        return "/uploads/" + imageFilename;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public int getStock() { return stock; }
    public String getImageFilename() { return imageFilename; }
    public User getSeller() { return seller; }
    public Instant getCreatedAt() { return createdAt; }
}
