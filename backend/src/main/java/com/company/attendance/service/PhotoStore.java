package com.company.attendance.service;

import com.company.attendance.AppProperties;
import com.company.attendance.model.PunchRepository;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class PhotoStore {
    private final Path dir;
    private final AppProperties props;
    private final PunchRepository punches;

    public PhotoStore(AppProperties props, PunchRepository punches) throws IOException {
        this.props = props;
        this.punches = punches;
        this.dir = Files.createDirectories(Path.of(props.photoDir()));
    }

    /** Decodes and re-encodes the upload: rejects non-images and strips hidden metadata. */
    public String save(MultipartFile photo) {
        try (ImageInputStream in = ImageIO.createImageInputStream(photo.getInputStream())) {
            var readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw bad();
            ImageReader reader = readers.next();
            BufferedImage image;
            try {
                reader.setInput(in);
                if (!"JPEG".equalsIgnoreCase(reader.getFormatName())
                        || (long) reader.getWidth(0) * reader.getHeight(0) > 20_000_000L) {
                    throw bad();
                }
                image = reader.read(0);
            } finally {
                reader.dispose();
            }
            String name = UUID.randomUUID() + ".jpg";
            ImageIO.write(image, "jpg", dir.resolve(name).toFile());
            return name;
        } catch (IOException e) {
            throw bad();
        }
    }

    public byte[] read(String name) {
        if (name == null) throw new ApiException(HttpStatus.NOT_FOUND, "Photo no longer stored");
        try {
            return Files.readAllBytes(dir.resolve(name));
        } catch (IOException e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Photo not found");
        }
    }

    /** Daily: delete photos past the retention period (attendance records are kept). */
    @Scheduled(cron = "0 30 2 * * *")
    @Transactional
    public void purge() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(props.photoRetentionDays()));
        for (var punch : punches.findByAtBeforeAndPhotoFileNotNull(cutoff)) {
            try {
                Files.deleteIfExists(dir.resolve(punch.photoFile));
                punch.photoFile = null;
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    private static ApiException bad() {
        return new ApiException(HttpStatus.BAD_REQUEST, "A valid JPEG photo is required");
    }
}
