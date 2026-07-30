package com.shopflow.catalog.service.impl;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.shopflow.catalog.exception.BlobStorageException;
import com.shopflow.catalog.service.BlobStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

/**
 * Uploads product images to Azure Blob Storage using the Azure Storage Blob SDK,
 * auto-configured by spring-cloud-azure-starter-storage-blob (DefaultAzureCredential /
 * managed identity in the "azure" profile, account-key based in "local").
 */
@Service
public class AzureBlobStorageService implements BlobStorageService {

    private static final Logger log = LoggerFactory.getLogger(AzureBlobStorageService.class);

    private final BlobServiceClient blobServiceClient;
    private final String containerName;

    public AzureBlobStorageService(BlobServiceClient blobServiceClient,
                                    @Value("${catalog.blob.container-name:product-images}") String containerName) {
        this.blobServiceClient = blobServiceClient;
        this.containerName = containerName;
    }

    @Override
    public String upload(MultipartFile file, String blobName) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        try {
            BlobContainerClient containerClient = blobServiceClient.getBlobContainerClient(containerName);
            if (!containerClient.exists()) {
                containerClient.create();
            }

            BlobClient blobClient = containerClient.getBlobClient(blobName);
            try (InputStream inputStream = file.getInputStream()) {
                blobClient.upload(inputStream, file.getSize(), true);
            }

            if (file.getContentType() != null) {
                blobClient.setHttpHeaders(new BlobHttpHeaders().setContentType(file.getContentType()));
            }

            String url = blobClient.getBlobUrl();
            log.info("Uploaded product image blob '{}' to container '{}'", blobName, containerName);
            return url;
        } catch (IOException e) {
            throw new BlobStorageException("Failed to read uploaded file for blob '" + blobName + "'", e);
        } catch (RuntimeException e) {
            throw new BlobStorageException("Failed to upload blob '" + blobName + "' to container '" + containerName + "'", e);
        }
    }
}
