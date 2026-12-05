package com.mytube.storage;

import com.mytube.common.ApiException;
import com.mytube.config.AppProperties;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Saves uploaded files on the local disk:
 *   uploads/videos/...      and      uploads/thumbnails/...
 * Swap this class for an S3 / OCI Object Storage version later if you deploy.
 */
@Service
public class StorageService {

    public enum Folder { VIDEOS, THUMBNAILS }

    private final Path root;

    public StorageService(AppProperties props) {
        this.root = Path.of(props.storage().location()).toAbsolutePath().normalize();
    }

    @PostConstruct
    void init() throws IOException {
        for (Folder f : Folder.values()) {
            Files.createDirectories(dir(f));
        }
    }

    /** Stores the file and returns the generated file name. */
    public String store(MultipartFile file, Folder folder) {
        String ext = StringUtils.getFilenameExtension(file.getOriginalFilename());
        String name = UUID.randomUUID() + (ext != null ? "." + ext.toLowerCase() : "");
        Path target = dir(folder).resolve(name);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save file");
        }
        return name;
    }

    public Resource load(String name, Folder folder) {
        Path file = dir(folder).resolve(name).normalize();
        if (!file.startsWith(dir(folder)) || !Files.isReadable(file)) {
            throw ApiException.notFound("File");
        }
        return new FileSystemResource(file);
    }

    public void delete(String name, Folder folder) {
        if (name == null) return;
        try {
            Files.deleteIfExists(dir(folder).resolve(name).normalize());
        } catch (IOException ignored) {
            // not critical: the DB row is already gone
        }
    }

    private Path dir(Folder folder) {
        return root.resolve(folder.name().toLowerCase());
    }
}
