package lk.syntaurix.classkit.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.syntaurix.classkit.config.AppProperties;
import lk.syntaurix.classkit.exceptions.ApiException;
import lk.syntaurix.classkit.service.ImageUploadService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class ImageUploadServiceImpl implements ImageUploadService {

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif"
    );

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public ImageUploadServiceImpl(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(15000);
        factory.setReadTimeout(20000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public UploadResult uploadImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("FILE_REQUIRED", "Please select an image file to upload.");
        }
        String ct = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        if (!ALLOWED_IMAGE_TYPES.contains(ct)) {
            throw ApiException.badRequest("INVALID_IMAGE_TYPE",
                    "Only JPEG, PNG, WEBP, or GIF images are supported.");
        }
        long maxBytes = appProperties.getUpload().getMaxBytes();
        if (file.getSize() > maxBytes) {
            throw ApiException.badRequest("FILE_TOO_LARGE",
                    "Image exceeds maximum allowed size of " + (maxBytes / 1024 / 1024) + " MB.");
        }

        String origName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "image.jpg";
        if ("cloudinary".equalsIgnoreCase(appProperties.getUpload().getProvider())) {
            return uploadToCloudinary(file, origName);
        }
        return uploadLocally(file, origName, ct);
    }

    private UploadResult uploadToCloudinary(MultipartFile file, String origName) {
        var cfg = appProperties.getUpload().getCloudinary();
        if (cfg.getCloudName() == null || cfg.getApiKey() == null || cfg.getApiSecret() == null) {
            throw ApiException.serviceUnavailable("UPLOAD_NOT_CONFIGURED", "Cloudinary credentials are not configured.");
        }
        try {
            long timestamp = System.currentTimeMillis() / 1000L;
            String folder = cfg.getFolder() != null ? cfg.getFolder().trim() : "classKit";
            String toSign = "folder=" + folder + "&timestamp=" + timestamp + cfg.getApiSecret();
            String signature = sha1Hex(toSign);

            byte[] bytes = file.getBytes();
            HttpHeaders fileHeaders = new HttpHeaders();
            fileHeaders.setContentType(MediaType.parseMediaType(
                    file.getContentType() != null ? file.getContentType() : "image/jpeg"));
            ByteArrayResource resource = new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    return origName;
                }
            };
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new HttpEntity<>(resource, fileHeaders));
            body.add("api_key", cfg.getApiKey());
            body.add("timestamp", String.valueOf(timestamp));
            body.add("folder", folder);
            body.add("signature", signature);

            String url = "https://api.cloudinary.com/v1_1/" + cfg.getCloudName().trim() + "/image/upload";
            String raw = restClient.post()
                    .uri(url)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(raw);
            String secureUrl = root.path("secure_url").asText();
            String publicId = root.path("public_id").asText();
            log.info("Uploaded image to Cloudinary folder={} publicId={}", folder, publicId);
            return new UploadResult(secureUrl, publicId, "cloudinary", origName, file.getSize());
        } catch (Exception ex) {
            log.error("Cloudinary upload failed: {}", ex.getMessage());
            throw ApiException.serviceUnavailable("IMAGE_UPLOAD_FAILED",
                    "Could not upload image to Cloudinary. Please try again.");
        }
    }

    private UploadResult uploadLocally(MultipartFile file, String origName, String ct) {
        try {
            String ext = ct.contains("png") ? ".png" : ct.contains("webp") ? ".webp" : ".jpg";
            String key = UUID.randomUUID() + ext;
            Path dir = Paths.get(appProperties.getUpload().getDir()).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Files.write(dir.resolve(key), file.getBytes());
            String base = appProperties.getUpload().getBaseUrl();
            String url = (base != null && !base.isBlank() ? base.replaceAll("/+$", "") : "") + "/uploads/" + key;
            return new UploadResult(url, key, "local", origName, file.getSize());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store local image", ex);
        }
    }

    private String sha1Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            return HexFormat.of().formatHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 unavailable", e);
        }
    }
}
