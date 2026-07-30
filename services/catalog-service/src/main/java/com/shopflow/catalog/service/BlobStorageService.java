package com.shopflow.catalog.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * Abstraction over the underlying blob storage provider so it can be mocked in tests
 * and swapped without touching callers (ProductService).
 */
public interface BlobStorageService {

    /**
     * Uploads the given file to the configured container and returns the publicly
     * addressable URL of the resulting blob.
     *
     * @param file      multipart file to upload
     * @param blobName  desired blob name (should be unique, e.g. prefixed with product id + UUID)
     * @return the URL of the uploaded blob
     */
    String upload(MultipartFile file, String blobName);
}
