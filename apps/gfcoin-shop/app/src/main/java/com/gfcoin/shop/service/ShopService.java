package com.gfcoin.shop.service;

import com.gfcoin.shop.model.Product;
import com.gfcoin.shop.model.Transaction;
import com.gfcoin.shop.model.User;
import com.gfcoin.shop.repository.ProductRepository;
import com.gfcoin.shop.repository.TransactionRepository;
import com.gfcoin.shop.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ShopService {

    private static final BigDecimal MAX_PRICE = new BigDecimal("1000000");

    private final ProductRepository products;
    private final UserRepository users;
    private final TransactionRepository transactions;
    private final StorageService storage;
    private final EntityManager entityManager;

    public ShopService(ProductRepository products, UserRepository users,
                       TransactionRepository transactions, StorageService storage,
                       EntityManager entityManager) {
        this.products = products;
        this.users = users;
        this.transactions = transactions;
        this.storage = storage;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<Product> listProducts(String query) {
        if (query == null || query.isBlank()) {
            return products.findAllByOrderByCreatedAtDesc();
        }
        return products.findByNameContainingIgnoreCaseOrderByCreatedAtDesc(query.trim());
    }

    @Transactional(readOnly = true)
    public Product getProduct(Long id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("Produto não encontrado."));
    }

    @Transactional(readOnly = true)
    public List<Product> productsOf(User seller) {
        return products.findBySellerOrderByCreatedAtDesc(seller);
    }

    @Transactional(readOnly = true)
    public List<Transaction> purchasesOf(User user) {
        return transactions.findByBuyerOrderByCreatedAtDesc(user);
    }

    @Transactional(readOnly = true)
    public List<Transaction> salesOf(User user) {
        return transactions.findBySellerOrderByCreatedAtDesc(user);
    }

    @Transactional(readOnly = true)
    public List<Transaction> transactionsOf(User user) {
        return transactions.findAllInvolving(user);
    }

    @Transactional
    public Product createProduct(String sellerUsername, String name, String description,
                                 BigDecimal price, Integer stock, MultipartFile photo) {
        User seller = users.findByUsernameIgnoreCase(sellerUsername)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        String n = name == null ? "" : name.trim();
        String d = description == null ? "" : description.trim();
        if (n.isEmpty() || n.length() > 120) {
            throw new BusinessException("O nome do produto é obrigatório (máx. 120 caracteres).");
        }
        if (d.isEmpty() || d.length() > 2000) {
            throw new BusinessException("A descrição é obrigatória (máx. 2000 caracteres).");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0 || price.compareTo(MAX_PRICE) > 0) {
            throw new BusinessException("O preço deve ser maior que 0 e no máximo 1.000.000 GFCoin.");
        }
        if (price.scale() > 2) {
            throw new BusinessException("O preço aceita no máximo 2 casas decimais.");
        }
        int qty = stock == null ? 1 : stock;
        if (qty < 1 || qty > 10_000) {
            throw new BusinessException("O estoque deve estar entre 1 e 10.000.");
        }

        String filename = storage.store(photo);
        try {
            return products.save(new Product(n, d, price.setScale(2, RoundingMode.UNNECESSARY), qty, filename, seller));
        } catch (RuntimeException e) {
            storage.delete(filename);
            throw e;
        }
    }

    /**
     * Compra uma unidade do produto: debita o preço do comprador, credita o vendedor,
     * baixa o estoque e registra a transação — tudo numa única transação de banco.
     * Produto e usuários são bloqueados (lock pessimista) para evitar gasto duplo/concorrência.
     */
    @Transactional
    public Transaction buy(Long productId, String buyerUsername) {
        Product product = products.findByIdForUpdate(productId)
                .orElseThrow(() -> new NotFoundException("Produto não encontrado."));
        User buyerRef = users.findByUsernameIgnoreCase(buyerUsername)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));
        User sellerRef = product.getSeller();

        if (buyerRef.getId().equals(sellerRef.getId())) {
            throw new BusinessException("Você não pode comprar o seu próprio produto.");
        }
        if (!product.isAvailable()) {
            throw new BusinessException("Produto esgotado.");
        }

        // Bloqueia sempre na mesma ordem (menor id primeiro) para evitar deadlock
        // (refresh + lock garante que o saldo lido é o valor atual do banco)
        User buyer = buyerRef, seller = sellerRef;
        if (buyer.getId() < seller.getId()) {
            lockAndRefresh(buyer);
            lockAndRefresh(seller);
        } else {
            lockAndRefresh(seller);
            lockAndRefresh(buyer);
        }

        BigDecimal price = product.getPrice();
        if (buyer.getBalance().compareTo(price) < 0) {
            throw new BusinessException("Saldo insuficiente: você tem " + buyer.getBalance()
                    + " GFCoin e o produto custa " + price + " GFCoin.");
        }

        buyer.debit(price);
        seller.credit(price);
        product.decrementStock();
        return transactions.save(new Transaction(product, buyer, seller, price));
    }

    private void lockAndRefresh(User user) {
        entityManager.refresh(user, LockModeType.PESSIMISTIC_WRITE);
    }
}
