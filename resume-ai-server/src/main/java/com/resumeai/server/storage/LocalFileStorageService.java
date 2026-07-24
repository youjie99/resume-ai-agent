package com.resumeai.server.storage;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
@ConditionalOnProperty(name = "storage.type", havingValue = "local", matchIfMissing = true)
public class LocalFileStorageService implements FileStorageService {
    private final Path root;

    public LocalFileStorageService(
            @org.springframework.beans.factory.annotation.Value("${storage.local-path:./data/uploads}") String path) {
        this.root = Path.of(path).toAbsolutePath().normalize();
    }

    @Override
    public String put(String key, MultipartFile file) throws IOException {
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new IOException("invalid storage key");
        Files.createDirectories(target.getParent());
        file.transferTo(target);
        return target.toString();
    }

    @Override
    public void delete(String key) throws IOException {
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new IOException("invalid storage key");
        Files.deleteIfExists(target);
    }
}
