package com.gfcoin.shop.controller;

import com.gfcoin.shop.model.Product;
import com.gfcoin.shop.model.Transaction;
import com.gfcoin.shop.model.User;
import com.gfcoin.shop.service.BusinessException;
import com.gfcoin.shop.service.NotFoundException;
import com.gfcoin.shop.service.ShopService;
import com.gfcoin.shop.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;

/** Interface web (Thymeleaf). */
@Controller
public class WebController {

    private final UserService userService;
    private final ShopService shop;

    public WebController(UserService userService, ShopService shop) {
        this.userService = userService;
        this.shop = shop;
    }

    /** Usuário logado disponível em todos os templates (navbar mostra o saldo). */
    @ModelAttribute("currentUser")
    public User currentUser(Principal principal) {
        if (principal == null) {
            return null;
        }
        try {
            return userService.getByUsername(principal.getName());
        } catch (NotFoundException e) {
            return null;
        }
    }

    // ---------- Vitrine ----------

    @GetMapping({"/", "/products"})
    public String index(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("products", shop.listProducts(q));
        model.addAttribute("q", q);
        return "index";
    }

    @GetMapping("/products/{id:\\d+}")
    public String product(@PathVariable Long id, Model model) {
        model.addAttribute("product", shop.getProduct(id));
        return "product";
    }

    @PostMapping("/products/{id:\\d+}/buy")
    public String buy(@PathVariable Long id, Principal principal, RedirectAttributes ra) {
        try {
            Transaction t = shop.buy(id, principal.getName());
            ra.addFlashAttribute("success", "Compra realizada! Você pagou " + t.getAmount()
                    + " GFCoin por \"" + t.getProduct().getName() + "\".");
        } catch (BusinessException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/products/" + id;
    }

    // ---------- Cadastro de produto ----------

    @GetMapping("/products/new")
    public String newProductForm(Model model) {
        model.addAttribute("form", new ProductForm());
        return "product-form";
    }

    @PostMapping("/products/new")
    public String createProduct(@ModelAttribute("form") ProductForm form, BindingResult binding,
                                @RequestParam(value = "photo", required = false) MultipartFile photo,
                                Principal principal, Model model, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            model.addAttribute("error", "Preço ou estoque em formato inválido. Use números, ex.: 49.90");
            return "product-form";
        }
        try {
            Product p = shop.createProduct(principal.getName(), form.getName(), form.getDescription(),
                    form.getPrice(), form.getStock(), photo);
            ra.addFlashAttribute("success", "Produto cadastrado com sucesso!");
            return "redirect:/products/" + p.getId();
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return "product-form";
        }
    }

    // ---------- Carteira ----------

    @GetMapping("/me")
    public String wallet(Principal principal, Model model) {
        User me = userService.getByUsername(principal.getName());
        model.addAttribute("myProducts", shop.productsOf(me));
        model.addAttribute("purchases", shop.purchasesOf(me));
        model.addAttribute("sales", shop.salesOf(me));
        return "wallet";
    }

    // ---------- Autenticação ----------

    @GetMapping("/login")
    public String login(Principal principal) {
        return principal != null ? "redirect:/" : "login";
    }

    @GetMapping("/register")
    public String registerForm(Principal principal) {
        return principal != null ? "redirect:/" : "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username, @RequestParam String password,
                           @RequestParam String confirmPassword, Model model, RedirectAttributes ra) {
        model.addAttribute("username", username);
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "As senhas não conferem.");
            return "register";
        }
        try {
            userService.register(username, password);
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return "register";
        }
        ra.addFlashAttribute("success", "Conta criada! Você ganhou 1000 GFCoin. Faça login para começar.");
        return "redirect:/login";
    }

    // ---------- Erros ----------

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(NotFoundException e, Model model) {
        model.addAttribute("message", e.getMessage());
        return "not-found";
    }

    /** Objeto de formulário do cadastro de produto. */
    public static class ProductForm {
        private String name;
        private String description;
        private BigDecimal price;
        private Integer stock = 1;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }
        public Integer getStock() { return stock; }
        public void setStock(Integer stock) { this.stock = stock; }
    }
}
