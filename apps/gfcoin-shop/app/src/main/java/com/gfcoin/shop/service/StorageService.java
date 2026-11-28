package com.gfcoin.shop.service;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

/**
 * Armazena as fotos dos produtos no sistema de arquivos (diretório configurado em app.upload-dir).
 * Os arquivos recebem nomes aleatórios (UUID) e só são aceitos JPEG, PNG, GIF e WEBP,
 * validados pelo conteúdo real do arquivo (assinatura/magic bytes), não apenas pela extensão.
 */
@Service
public class StorageService {

    private static final Logger log = LoggerFactory.getLogger(StorageService.class);

    private static final long MAX_BYTES = 5L * 1024 * 1024;

    private final Path root;

    public StorageService(@Value("${app.upload-dir}") String uploadDir) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    @PostConstruct
    void init() throws IOException {
        Files.createDirectories(root);
        log.info("Diretório de uploads: {}", root);
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Selecione uma foto para o produto.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException("A foto excede o tamanho máximo de 5 MB.");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException("Não foi possível ler a foto enviada.");
        }
        String ext = detectImageExtension(bytes)
                .orElseThrow(() -> new BusinessException("Formato de imagem não suportado. Use JPG, PNG, GIF ou WEBP."));
        String filename = UUID.randomUUID() + "." + ext;
        try {
            Files.write(root.resolve(filename), bytes);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao salvar a foto", e);
        }
        return filename;
    }

    /** Usado pelo seed de dados de demonstração. */
    public String storeRaw(InputStream in, String ext) throws IOException {
        String filename = UUID.randomUUID() + "." + ext;
        Files.copy(in, root.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
        return filename;
    }

    public Optional<Resource> load(String filename) {
        Path file = root.resolve(filename).normalize();
        // Impede path traversal (ex.: ../../etc/passwd)
        if (!file.getParent().equals(root) || !Files.isRegularFile(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(new UrlResource(file.toUri()));
        } catch (MalformedURLException e) {
            return Optional.empty();
        }
    }

    public void delete(String filename) {
        try {
            Path file = root.resolve(filename).normalize();
            if (file.getParent().equals(root)) {
                Files.deleteIfExists(file);
            }
        } catch (IOException e) {
            log.warn("Não foi possível apagar {}", filename, e);
        }
    }

    static Optional<String> detectImageExtension(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return Optional.of("jpg");
        }
        if (b.length >= 8 && Arrays.equals(Arrays.copyOf(b, 8),
                new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A})) {
            return Optional.of("png");
        }
        if (b.length >= 6 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8') {
            return Optional.of("gif");
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return Optional.of("webp");
        }
        return Optional.empty();
    }
}
