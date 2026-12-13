package lk.syntaurix.classkit.service;

import org.springframework.web.multipart.MultipartFile;

public interface ImageUploadService {
    UploadResult uploadImage(MultipartFile file);

    record UploadResult(String url, String publicId, String provider, String originalFilename, long sizeBytes) {
    }
}
