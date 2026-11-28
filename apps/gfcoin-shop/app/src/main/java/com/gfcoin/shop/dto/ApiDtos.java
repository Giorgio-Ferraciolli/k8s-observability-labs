package com.gfcoin.shop.dto;

import com.gfcoin.shop.model.Product;
import com.gfcoin.shop.model.Transaction;
import com.gfcoin.shop.model.User;

import java.math.BigDecimal;
import java.time.Instant;

/** DTOs (records) expostos pela API REST — nunca expõem o hash de senha. */
public final class ApiDtos {

    private ApiDtos() {
    }

    public record RegisterRequest(String username, String password) {
    }

    public record UserResponse(Long id, String username, BigDecimal balance, Instant createdAt) {
        public static UserResponse of(User u) {
            return new UserResponse(u.getId(), u.getUsername(), u.getBalance(), u.getCreatedAt());
        }
    }

    public record PublicUser(Long id, String username) {
        public static PublicUser of(User u) {
            return new PublicUser(u.getId(), u.getUsername());
        }
    }

    public record ProductResponse(Long id, String name, String description, BigDecimal price,
                                  int stock, String imageUrl, PublicUser seller, Instant createdAt) {
        public static ProductResponse of(Product p) {
            return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getPrice(),
                    p.getStock(), p.getImageUrl(), PublicUser.of(p.getSeller()), p.getCreatedAt());
        }
    }

    public record TransactionResponse(Long id, Long productId, String productName, PublicUser buyer,
                                      PublicUser seller, BigDecimal amount, Instant createdAt) {
        public static TransactionResponse of(Transaction t) {
            return new TransactionResponse(t.getId(), t.getProduct().getId(), t.getProduct().getName(),
                    PublicUser.of(t.getBuyer()), PublicUser.of(t.getSeller()), t.getAmount(), t.getCreatedAt());
        }
    }

    public record ErrorResponse(int status, String error, Instant timestamp) {
        public ErrorResponse(int status, String error) {
            this(status, error, Instant.now());
        }
    }
}
