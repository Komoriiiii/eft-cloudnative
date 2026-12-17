package cl.duoc.cloudnative.events.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
public class CloudStorageService {

    private static final Logger log = LoggerFactory.getLogger(CloudStorageService.class);

    @Value("${app.storage.mode:local}")
    private String storageMode;

    @Value("${app.storage.local-dir:/tmp/eventos-storage}")
    private String localDir;

    @Value("${app.storage.s3.bucket:duoc-eventos-cloud-storage}")
    private String bucketName;

    @Value("${app.storage.s3.region:us-east-1}")
    private String awsRegion;

    private S3Client buildS3Client() {
        return S3Client.builder()
                .region(Region.of(awsRegion))
                .build();
    }

    public StoredObject uploadEventImage(Long eventId, MultipartFile file) {
        String original = file.getOriginalFilename() == null ? "imagen.bin" : file.getOriginalFilename();
        String safeName = original.replaceAll("[^a-zA-Z0-9._-]", "_");
        String key = "events/" + eventId + "/" + UUID.randomUUID() + "-" + safeName;
        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

        try {
            byte[] bytes = file.getBytes();
            if ("s3".equalsIgnoreCase(storageMode)) {
                try (S3Client s3 = buildS3Client()) {
                    PutObjectRequest request = PutObjectRequest.builder()
                            .bucket(bucketName)
                            .key(key)
                            .contentType(contentType)
                            .build();
                    s3.putObject(request, RequestBody.fromBytes(bytes));
                }
                String url = String.format("https://%s.s3.%s.amazonaws.com/%s", bucketName, awsRegion, key);
                log.info("Imagen subida a AWS S3: s3://{}/{}", bucketName, key);
                return new StoredObject(key, url, contentType);
            }

            Path target = Path.of(localDir).resolve(key).normalize();
            Files.createDirectories(target.getParent());
            Files.write(target, bytes);
            String url = "/api/v1/events/" + eventId + "/image";
            log.info("Imagen guardada en almacenamiento local simulado: {}", target);
            return new StoredObject(key, url, contentType);
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo almacenar la imagen del evento", ex);
        }
    }

    public byte[] downloadObject(String key) {
        if ("s3".equalsIgnoreCase(storageMode)) {
            try (S3Client s3 = buildS3Client()) {
                GetObjectRequest request = GetObjectRequest.builder()
                        .bucket(bucketName)
                        .key(key)
                        .build();
                ResponseBytes<GetObjectResponse> response = s3.getObjectAsBytes(request);
                return response.asByteArray();
            }
        }
        try {
            Path target = Path.of(localDir).resolve(key).normalize();
            return Files.readAllBytes(target);
        } catch (IOException ex) {
            throw new IllegalStateException("No se encontro el archivo almacenado para la clave: " + key, ex);
        }
    }

    public record StoredObject(String key, String url, String contentType) {}
}
