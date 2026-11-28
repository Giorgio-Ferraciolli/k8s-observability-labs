package com.gfcoin.shop.controller;

import com.gfcoin.shop.dto.ApiDtos.ProductResponse;
import com.gfcoin.shop.dto.ApiDtos.RegisterRequest;
import com.gfcoin.shop.dto.ApiDtos.TransactionResponse;
import com.gfcoin.shop.dto.ApiDtos.UserResponse;
import com.gfcoin.shop.model.Product;
import com.gfcoin.shop.model.User;
import com.gfcoin.shop.service.ShopService;
import com.gfcoin.shop.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.net.URI;
import java.security.Principal;
import java.util.List;

/**
 * API REST do GFCoin Shop. Autenticação via HTTP Basic (usuário/senha do cadastro).
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    private final UserService userService;
    private final ShopService shop;

    public ApiController(UserService userService, ShopService shop) {
        this.userService = userService;
        this.shop = shop;
    }

    // ---------- Usuários ----------

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@RequestBody RegisterRequest req) {
        return UserResponse.of(userService.register(req.username(), req.password()));
    }

    @GetMapping("/me")
    public UserResponse me(Principal principal) {
        return UserResponse.of(userService.getByUsername(principal.getName()));
    }

    // ---------- Produtos ----------

    @GetMapping("/products")
    public List<ProductResponse> list(@RequestParam(required = false) String q) {
        return shop.listProducts(q).stream().map(ProductResponse::of).toList();
    }

    @GetMapping("/products/{id}")
    public ProductResponse get(@PathVariable Long id) {
        return ProductResponse.of(shop.getProduct(id));
    }

    @PostMapping(value = "/products", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductResponse> create(@RequestParam String name,
                                                  @RequestParam String description,
                                                  @RequestParam BigDecimal price,
                                                  @RequestParam(required = false) Integer stock,
                                                  @RequestParam MultipartFile photo,
                                                  Principal principal) {
        Product p = shop.createProduct(principal.getName(), name, description, price, stock, photo);
        return ResponseEntity.created(URI.create("/api/products/" + p.getId())).body(ProductResponse.of(p));
    }

    @PostMapping("/products/{id}/buy")
    public TransactionResponse buy(@PathVariable Long id, Principal principal) {
        return TransactionResponse.of(shop.buy(id, principal.getName()));
    }

    // ---------- Transações ----------

    @GetMapping("/me/transactions")
    public List<TransactionResponse> myTransactions(Principal principal) {
        User me = userService.getByUsername(principal.getName());
        return shop.transactionsOf(me).stream().map(TransactionResponse::of).toList();
    }

    @GetMapping("/me/products")
    public List<ProductResponse> myProducts(Principal principal) {
        User me = userService.getByUsername(principal.getName());
        return shop.productsOf(me).stream().map(ProductResponse::of).toList();
    }
}
