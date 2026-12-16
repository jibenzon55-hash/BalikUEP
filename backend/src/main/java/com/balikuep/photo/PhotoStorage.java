package com.balikuep.photo;

import com.balikuep.common.ApiException;
import com.balikuep.config.AppProperties;
import com.cloudinary.Cloudinary;
import com.cloudinary.Transformation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/** Checks photos and keeps them in Cloudinary, because Render does not keep uploaded files. */
@Component
public class PhotoStorage {

    private static final Logger log = LoggerFactory.getLogger(PhotoStorage.class);
    private static final int TIMEOUT_SECONDS = 30;

    /** Null when CLOUDINARY_URL is missing or wrong. The rest of the site still works. */
    private final Cloudinary cloudinary;

    public PhotoStorage(AppProperties properties) {
        this.cloudinary = connect(properties.cloudinaryUrl());
    }

    public Photo upload(MultipartFile file) {
        byte[] content = read(file);
        if (!PhotoType.isSupported(content)) {
            throw notAPhoto();
        }
        if (cloudinary == null) {
            throw unavailable();
        }
        Map<?, ?> result;
        try {
            result = cloudinary.uploader().upload(content, Map.of(
                    "folder", "balikuep",
                    // Saves space, and removes hidden details such as the GPS location
                    "transformation", new Transformation<>().width(1600).height(1600).crop("limit"),
                    "return_error", true));
        } catch (IOException | RuntimeException ex) {
            log.error("Cloudinary could not be reached", ex);
            throw unavailable();
        }
        if (result.get("error") instanceof Map<?, ?> error) {
            log.warn("Cloudinary refused a photo: {}", error.get("message"));
            boolean badFile = Integer.valueOf(400).equals(error.get("http_code"));
            throw badFile ? notAPhoto() : unavailable();
        }
        return new Photo((String) result.get("secure_url"), (String) result.get("public_id"));
    }

    /** A photo that stays behind does no harm, so a failure here is only logged. */
    public void delete(String photoId) {
        if (photoId == null || cloudinary == null) {
            return;
        }
        try {
            // "invalidate" also removes the copies on Cloudinary's delivery network
            cloudinary.uploader().destroy(photoId, Map.of("invalidate", true));
        } catch (IOException | RuntimeException ex) {
            log.warn("Photo {} was not deleted from Cloudinary", photoId, ex);
        }
    }

    private static Cloudinary connect(String url) {
        if (url == null || !url.matches("cloudinary://[^:@<>]+:[^:@<>]+@[^@<>]+")) {
            log.warn("CLOUDINARY_URL is missing or is not like cloudinary://KEY:SECRET@NAME, so photos are turned off");
            return null;
        }
        Cloudinary cloudinary = new Cloudinary(url);
        cloudinary.config.secure = true;
        cloudinary.config.timeout = TIMEOUT_SECONDS;
        return cloudinary;
    }

    private static byte[] read(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw ApiException.field("photo", "This photo could not be read. Choose it again.");
        }
    }

    private static ApiException notAPhoto() {
        return ApiException.field("photo", "Use a JPG, PNG, or WebP photo.");
    }

    private static ApiException unavailable() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "Photos can't be uploaded right now. Try again in a few minutes.");
    }
}
