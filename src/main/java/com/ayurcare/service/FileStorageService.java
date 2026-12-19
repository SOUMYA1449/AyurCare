package com.ayurcare.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.*;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {
	private static final Set<String> ALLOWED = Set.of("application/pdf", "image/jpeg", "image/png");
	private final Path root;

	public FileStorageService(@Value("${app.upload.dir}") String directory) throws IOException {
		root = Paths.get(directory).toAbsolutePath().normalize();
		Files.createDirectories(root);
	}
	//admin
	public Path loadPath(String storedName) {
	    if (storedName == null || storedName.isBlank()) {
	        throw new IllegalArgumentException("No file attached.");
	    }
	    Path file = root.resolve(storedName).normalize();
	    if (!file.startsWith(root) || !Files.exists(file)) {
	        throw new IllegalArgumentException("File not found.");
	    }
	    return file;
	}

	public StoredFile store(MultipartFile file) throws IOException {
		if (file == null || file.isEmpty())
			return new StoredFile(null, null);
		if (file.getSize() > 5 * 1024 * 1024)
			throw new IllegalArgumentException("File must be 5 MB or smaller.");
		if (!ALLOWED.contains(file.getContentType()))
			throw new IllegalArgumentException("Only PDF, JPG and PNG files are allowed.");
		String original = file.getOriginalFilename() == null ? "prescription"
				: Paths.get(file.getOriginalFilename()).getFileName().toString();
		String extension = original.lastIndexOf('.') >= 0 ? original.substring(original.lastIndexOf('.')).toLowerCase()
				: "";
		String stored = UUID.randomUUID() + extension;
		Path destination = root.resolve(stored).normalize();
		if (!destination.startsWith(root))
			throw new IllegalArgumentException("Invalid file name.");
		Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
		return new StoredFile(original, stored);
	}

	public record StoredFile(String originalName, String storedName) {
	}
}
