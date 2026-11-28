package com.gfcoin.shop.config;

import com.gfcoin.shop.model.Product;
import com.gfcoin.shop.model.User;
import com.gfcoin.shop.repository.ProductRepository;
import com.gfcoin.shop.repository.UserRepository;
import com.gfcoin.shop.service.StorageService;
import com.gfcoin.shop.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.math.BigDecimal;

/**
 * Cria dados de demonstração na primeira execução (banco vazio):
 * usuários "alice" e "bob" (senha: senha123) e alguns produtos com foto.
 * Desative com SEED_DEMO_DATA=false.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final boolean enabled;
    private final UserRepository users;
    private final ProductRepository products;
    private final UserService userService;
    private final StorageService storage;

    public DataSeeder(@Value("${app.seed-demo-data}") boolean enabled, UserRepository users,
                      ProductRepository products, UserService userService, StorageService storage) {
        this.enabled = enabled;
        this.users = users;
        this.products = products;
        this.userService = userService;
        this.storage = storage;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if (!enabled || users.count() > 0) {
            return;
        }
        User alice = userService.register("alice", "senha123");
        User bob = userService.register("bob", "senha123");

        add(alice, "Caneca GFCoin", "Caneca de cerâmica 350 ml com o logo da GFCoin. Ideal para o café da manhã.",
                "45.00", 10, "caneca.png");
        add(alice, "Camiseta Dev", "Camiseta 100% algodão, estampa minimalista. Tamanhos P a GG.",
                "120.00", 5, "camiseta.png");
        add(bob, "Fone Bluetooth", "Fone sem fio com cancelamento de ruído e bateria de 30 horas.",
                "350.00", 3, "fone.png");
        add(bob, "Planta Suculenta", "Suculenta em vaso de cerâmica. Pouca manutenção, muito charme.",
                "30.00", 8, "planta.png");

        log.info("Dados de demonstração criados: usuários alice/bob (senha: senha123).");
    }

    private void add(User seller, String name, String desc, String price, int stock, String image) throws Exception {
        try (InputStream in = new ClassPathResource("sample-images/" + image).getInputStream()) {
            String filename = storage.storeRaw(in, "png");
            products.save(new Product(name, desc, new BigDecimal(price), stock, filename, seller));
        }
    }
}
