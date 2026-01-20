package com.trm.mcp.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Service for file operations with proper encoding and validation.
 *
 * <p>All file operations use UTF-8 encoding and validate paths before accessing files.
 */
@Service
public class FileOperationService {

  private static final Logger log = LoggerFactory.getLogger(FileOperationService.class);

  /**
   * Reads file content as UTF-8 string.
   *
   * @param filePath Path to file to read
   * @return File content as string
   * @throws IllegalArgumentException if filePath is null or not a regular file
   * @throws IOException if file cannot be read
   */
  public String readFile(Path filePath) throws IOException {
    if (filePath == null) {
      throw new IllegalArgumentException("filePath cannot be null");
    }

    if (!Files.exists(filePath)) {
      throw new IOException("File does not exist: " + filePath);
    }

    if (!Files.isRegularFile(filePath)) {
      throw new IOException("Path is not a regular file: " + filePath);
    }

    if (!Files.isReadable(filePath)) {
      throw new IOException("File is not readable: " + filePath);
    }

    log.debug("Reading file: {}", filePath);

    return Files.readString(filePath, StandardCharsets.UTF_8);
  }

  /**
   * Writes content to file as UTF-8 string, creating parent directories if needed.
   *
   * @param filePath Path to file to write
   * @param content Content to write
   * @throws IllegalArgumentException if filePath or content is null
   * @throws IOException if file cannot be written
   */
  public void writeFile(Path filePath, String content) throws IOException {
    if (filePath == null) {
      throw new IllegalArgumentException("filePath cannot be null");
    }

    if (content == null) {
      throw new IllegalArgumentException("content cannot be null");
    }

    // Create parent directories if they don't exist
    Path parent = filePath.getParent();
    if (parent != null && !Files.exists(parent)) {
      log.debug("Creating parent directories for: {}", filePath);
      Files.createDirectories(parent);
    }

    log.debug("Writing file: {}", filePath);

    Files.writeString(filePath, content, StandardCharsets.UTF_8);
  }

  /**
   * Checks if a file exists.
   *
   * @param filePath Path to check
   * @return true if file exists and is a regular file
   */
  public boolean fileExists(Path filePath) {
    if (filePath == null) {
      return false;
    }
    return Files.exists(filePath) && Files.isRegularFile(filePath);
  }

  /**
   * Deletes a file.
   *
   * @param filePath Path to file to delete
   * @return true if file was deleted, false if it didn't exist
   * @throws IOException if deletion fails
   */
  public boolean deleteFile(Path filePath) throws IOException {
    if (filePath == null) {
      return false;
    }

    if (!Files.exists(filePath)) {
      return false;
    }

    log.debug("Deleting file: {}", filePath);
    Files.delete(filePath);
    return true;
  }

  /**
   * Creates parent directories for a file path.
   *
   * @param filePath Path to file
   * @throws IOException if directories cannot be created
   */
  public void createParentDirectories(Path filePath) throws IOException {
    if (filePath == null) {
      throw new IllegalArgumentException("filePath cannot be null");
    }

    Path parent = filePath.getParent();
    if (parent != null && !Files.exists(parent)) {
      log.debug("Creating directories: {}", parent);
      Files.createDirectories(parent);
    }
  }
}
