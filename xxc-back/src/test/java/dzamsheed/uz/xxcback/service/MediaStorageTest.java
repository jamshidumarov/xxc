package dzamsheed.uz.xxcback.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.*;

class MediaStorageTest {

    @TempDir Path dir;
    MediaStorage media;

    @BeforeEach
    void setUp() throws IOException { media = new MediaStorage(dir, 0); }

    private static byte[] encode(int w, int h, int type, String format) throws IOException {
        BufferedImage image = new BufferedImage(w, h, type);
        image.setRGB(0, 0, Color.RED.getRGB());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertThat(ImageIO.write(image, format, out)).isTrue();
        return out.toByteArray();
    }

    private BufferedImage read(String url) throws IOException { return ImageIO.read(media.publicDir().resolve(url.substring(7)).toFile()); }

    @Test
    void largePhotoIsResizedWithVariantsAndFullyDeleted() throws IOException {
        String url = media.saveImage(encode(6000, 4500, BufferedImage.TYPE_INT_RGB, "jpg"), "products");
        assertThat(url).matches("/media/products/[0-9a-f-]{36}-1600x1200\\.jpg");
        assertThat(read(url).getWidth()).isEqualTo(1600);
        assertThat(read(url.replace(".jpg", "-w480.jpg")).getHeight()).isEqualTo(360);
        assertThat(read(url.replace(".jpg", "-w960.jpg")).getHeight()).isEqualTo(720);
        media.deleteAfterCommit(url);
        try (var left = Files.list(media.publicDir().resolve("products"))) { assertThat(left).isEmpty(); }
    }

    @Test
    void smallPhotoIsNotEnlargedAndTransparencyBecomesWhite() throws IOException {
        String url = media.saveImage(encode(300, 200, BufferedImage.TYPE_INT_ARGB, "png"), "portfolio");
        assertThat(url).endsWith("-300x200.jpg");
        assertThat(new Color(read(url).getRGB(150, 100)).getRed()).isGreaterThan(250);
        try (var files = Files.list(media.publicDir().resolve("portfolio"))) { assertThat(files).hasSize(1); }
    }

    /** Telefon surati yotiq saqlanib, EXIF'da "90° buril" deb yozilgan bo'ladi. */
    @Test
    void exifRotationIsApplied() throws IOException {
        byte[] jpg = encode(400, 200, BufferedImage.TYPE_INT_RGB, "jpg");
        byte[] exif = {(byte) 0xFF, (byte) 0xE1, 0, 34, 'E', 'x', 'i', 'f', 0, 0, 'M', 'M', 0, 42, 0, 0, 0, 8,
                0, 1, 1, 0x12, 0, 3, 0, 0, 0, 1, 0, 6, 0, 0, 0, 0, 0, 0};
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(jpg, 0, 2); out.write(exif); out.write(jpg, 2, jpg.length - 2);
        assertThat(media.saveImage(out.toByteArray(), "products")).endsWith("-200x400.jpg");
    }

    @Test
    void webpIsAccepted() throws IOException {
        try (var files = Files.list(Path.of("../xxc-front/public/resources/webp"))) {
            byte[] webp = Files.readAllBytes(files.filter(f -> f.toString().endsWith(".webp")).findFirst().orElseThrow());
            assertThat(media.saveImage(webp, "products")).startsWith("/media/products/");
        }
    }

    @Test
    void rejectsGarbageAndForeignPaths() throws IOException {
        assertThatIllegalArgumentException().isThrownBy(() -> media.saveImage(new byte[]{1, 2, 3}, "products")).withMessageContaining("JPG");
        assertThatIllegalArgumentException().isThrownBy(() -> media.attachment("../public/products/x.jpg"));
        Path outside = Files.createFile(dir.resolve("x.jpg"));
        media.deleteAfterCommit("/media/../x.jpg");
        media.deleteAfterCommit("/resources/founders.jpg");
        assertThat(outside).exists();
    }

    @Test
    void attachmentsStopWhenDiskIsAlmostFull() throws IOException {
        MediaStorage full = new MediaStorage(dir, Long.MAX_VALUE / 1024 / 1024);
        assertThatThrownBy(() -> full.saveAttachment(new byte[]{1}, "image/png")).hasMessageContaining("saqlab bo'lmadi");
        assertThat(media.attachment(media.saveAttachment(new byte[]{1}, "image/png"))).exists().hasExtension("png");
    }
}
