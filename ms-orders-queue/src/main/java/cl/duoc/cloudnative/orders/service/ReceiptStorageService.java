package cl.duoc.cloudnative.orders.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
public class ReceiptStorageService {

    private static final Logger log = LoggerFactory.getLogger(ReceiptStorageService.class);
    private final ObjectMapper mapper;

    @Value("${app.storage.mode:local}")
    private String mode;

    @Value("${app.storage.local-dir:/tmp/eventos-storage}")
    private String localDir;

    @Value("${app.storage.s3.bucket:duoc-eventos-cloud-storage}")
    private String bucket;

    @Value("${app.storage.s3.region:us-east-1}")
    private String region;

    public ReceiptStorageService(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public StoredReceipt saveReceiptJson(Long orderId, Object summaryObject) {
        String key = "receipts/comprobante-orden-" + orderId + ".json";
        try {
            byte[] jsonBytes = mapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(summaryObject)
                    .getBytes(StandardCharsets.UTF_8);

            if ("s3".equalsIgnoreCase(mode)) {
                try (S3Client s3 = S3Client.builder().region(Region.of(region)).build()) {
                    s3.putObject(PutObjectRequest.builder()
                                    .bucket(bucket)
                                    .key(key)
                                    .contentType("application/json")
                                    .build(),
                            RequestBody.fromBytes(jsonBytes));
                }
                String s3Url = String.format("https://%s.s3.%s.amazonaws.com/%s", bucket, region, key);
                log.info("Comprobante subido a AWS S3: {}", s3Url);
                return new StoredReceipt(key, s3Url);
            }

            Path target = Path.of(localDir).resolve(key).normalize();
            Files.createDirectories(target.getParent());
            Files.write(target, jsonBytes);
            String localUrl = "/api/v1/orders/" + orderId + "/receipt";
            log.info("Comprobante guardado en modo local: {}", target);
            return new StoredReceipt(key, localUrl);
        } catch (IOException ex) {
            throw new IllegalStateException("Error guardando comprobante JSON", ex);
        }
    }

    public String readReceiptJson(String key) {
        if ("s3".equalsIgnoreCase(mode)) {
            try (S3Client s3 = S3Client.builder().region(Region.of(region)).build()) {
                return s3.getObjectAsBytes(GetObjectRequest.builder()
                        .bucket(bucket).key(key).build()).asUtf8String();
            }
        }
        try {
            Path target = Path.of(localDir).resolve(key).normalize();
            return Files.readString(target, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo leer el comprobante: " + key, ex);
        }
    }

    public record StoredReceipt(String key, String url) {}
}
