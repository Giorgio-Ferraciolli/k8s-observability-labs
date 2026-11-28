package com.gfcoin.shop;

import com.gfcoin.shop.model.Product;
import com.gfcoin.shop.model.User;
import com.gfcoin.shop.repository.UserRepository;
import com.gfcoin.shop.service.BusinessException;
import com.gfcoin.shop.service.ShopService;
import com.gfcoin.shop.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"app.upload-dir=target/test-uploads", "app.seed-demo-data=false"})
@AutoConfigureMockMvc
class ShopFlowTest {

    /** PNG 1x1 válido. */
    static final byte[] PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==");

    @Autowired UserService userService;
    @Autowired ShopService shop;
    @Autowired UserRepository users;
    @Autowired MockMvc mvc;

    @Test
    void novoUsuarioComecaCom1000() {
        User u = userService.register("novato", "segredo1");
        assertThat(u.getBalance()).isEqualByComparingTo("1000");
    }

    @Test
    void compraDebitaCompradorECreditaVendedor() {
        userService.register("vendedor1", "segredo1");
        userService.register("comprador1", "segredo1");
        Product p = shop.createProduct("vendedor1", "Livro", "Livro usado", new BigDecimal("250.50"), 2,
                new MockMultipartFile("photo", "x.png", "image/png", PNG));

        shop.buy(p.getId(), "comprador1");

        assertThat(users.findByUsernameIgnoreCase("comprador1").orElseThrow().getBalance()).isEqualByComparingTo("749.50");
        assertThat(users.findByUsernameIgnoreCase("vendedor1").orElseThrow().getBalance()).isEqualByComparingTo("1250.50");
        assertThat(shop.getProduct(p.getId()).getStock()).isEqualTo(1);
    }

    @Test
    void naoPermiteSaldoInsuficienteNemComprarProprioProduto() {
        userService.register("vendedor2", "segredo1");
        userService.register("comprador2", "segredo1");
        Product caro = shop.createProduct("vendedor2", "Carro", "Carro", new BigDecimal("5000"), 1,
                new MockMultipartFile("photo", "x.png", "image/png", PNG));

        assertThatThrownBy(() -> shop.buy(caro.getId(), "comprador2")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> shop.buy(caro.getId(), "vendedor2")).isInstanceOf(BusinessException.class);
        assertThat(users.findByUsernameIgnoreCase("comprador2").orElseThrow().getBalance()).isEqualByComparingTo("1000");
    }

    @Test
    void rejeitaArquivoQueNaoEImagem() {
        userService.register("vendedor3", "segredo1");
        assertThatThrownBy(() -> shop.createProduct("vendedor3", "X", "Y", BigDecimal.TEN, 1,
                new MockMultipartFile("photo", "x.png", "image/png", "<script>".getBytes())))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void fluxoCompletoPelaApiRest() throws Exception {
        mvc.perform(post("/api/auth/register").contentType("application/json")
                        .content("{\"username\":\"apivend\",\"password\":\"segredo1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance").value(1000));
        mvc.perform(post("/api/auth/register").contentType("application/json")
                        .content("{\"username\":\"apicomp\",\"password\":\"segredo1\"}"))
                .andExpect(status().isCreated());

        String body = mvc.perform(multipart("/api/products")
                        .file(new MockMultipartFile("photo", "foto.png", "image/png", PNG))
                        .param("name", "Teclado").param("description", "Mecânico").param("price", "100")
                        .with(httpBasic("apivend", "segredo1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imageUrl").exists())
                .andReturn().getResponse().getContentAsString();
        String id = body.replaceAll("^\\{\"id\":(\\d+),.*$", "$1");
        String imageUrl = body.replaceAll(".*\"imageUrl\":\"([^\"]+)\".*", "$1");

        mvc.perform(get(imageUrl)).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
        mvc.perform(get("/api/products")).andExpect(status().isOk());

        mvc.perform(post("/api/products/" + id + "/buy").with(httpBasic("apicomp", "segredo1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(100.0));
        mvc.perform(get("/api/me").with(httpBasic("apicomp", "segredo1")))
                .andExpect(jsonPath("$.balance").value(900.0));

        // esgotado
        mvc.perform(post("/api/products/" + id + "/buy").with(httpBasic("apicomp", "segredo1")))
                .andExpect(status().isBadRequest());
        // sem autenticação
        mvc.perform(post("/api/products/" + id + "/buy")).andExpect(status().isUnauthorized());
    }

    @Test
    void paginasPublicasCarregam() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/register")).andExpect(status().isOk());
        mvc.perform(get("/products/new")).andExpect(status().is3xxRedirection());
    }
}
