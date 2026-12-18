package dzamsheed.uz.xxcback.service;

import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import net.coobird.thumbnailator.filters.ImageFilter;
import net.coobird.thumbnailator.util.exif.ExifFilterUtils;
import net.coobird.thumbnailator.util.exif.Orientation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Yuklangan fayllar serverning o'zida saqlanadi (Docker volume).
 * <pre>
 * public/products/{uuid}-{eni}x{bo'yi}.jpg        saytda /media/products/... bo'lib ochiladi
 * public/products/{uuid}-{eni}x{bo'yi}-w480.jpg   srcset uchun kichik nusxa (xxc-front/src/lib/images.js)
 * private/contacts/{uuid}.pdf                     mijoz fayli: saytdan ochilmaydi, faqat bot yuboradi
 * </pre>
 * Fayllar DB tranzaksiyasiga bog'langan: rollback bo'lsa yangi fayl o'chadi, eski fayl esa faqat commit'dan keyin o'chadi.
 */
@Service
@Slf4j
public class MediaStorage {

    public static final String URL_PREFIX = "/media/";

    private static final int MAX_SIDE = 1600;
    private static final int[] WIDTHS = {480, 960};
    private static final long MAX_PIXELS = 50_000_000;
    private static final Pattern PUBLIC_URL = Pattern.compile("/media/([a-z]+)/([0-9a-f-]{36}-\\d+x\\d+)\\.jpg");
    private static final Pattern PRIVATE_KEY = Pattern.compile("contacts/[0-9a-f-]{36}\\.[a-z0-9]{1,5}");

    private final Path publicDir;
    private final Path privateDir;
    private final long minFreeBytes;

    public MediaStorage(@Value("${app.media.dir}") Path dir, @Value("${app.media.min-free-mb}") long minFreeMb) throws IOException {
        publicDir = Files.createDirectories(dir.resolve("public")).toAbsolutePath();
        privateDir = Files.createDirectories(dir.resolve("private")).toAbsolutePath();
        minFreeBytes = minFreeMb * 1024 * 1024;
    }

    public Path publicDir() { return publicDir; }

    /** Suratni to'g'ri holatga buradi, kichraytiradi va JPEG qilib yozadi (EXIF, jumladan GPS, qolmaydi). @return sayt uchun URL */
    public synchronized String saveImage(byte[] content, String folder) { // navbat bilan: har biri ko'p xotira oladi
        BufferedImage image = decode(content);
        String name = UUID.randomUUID() + "-" + image.getWidth() + "x" + image.getHeight();
        List<Path> written = new ArrayList<>();
        deleteOnRollback(written);
        try {
            Path dir = Files.createDirectories(publicDir.resolve(folder));
            write(image, image.getWidth(), dir.resolve(name + ".jpg"), written);
            for (int w : WIDTHS) {
                if (image.getWidth() > w) write(image, w, dir.resolve(name + "-w" + w + ".jpg"), written);
            }
            return URL_PREFIX + folder + "/" + name + ".jpg";
        } catch (IOException e) {
            written.forEach(MediaStorage::deleteQuietly);
            throw new UncheckedIOException("Rasmni saqlab bo'lmadi", e);
        }
    }

    /** Mijoz fayli, o'zgarishsiz. @return bazada saqlanadigan kalit */
    public String saveAttachment(byte[] content, String contentType) {
        String extension = contentType.equals("application/pdf") ? "pdf" : contentType.replaceFirst("^image/", "").replaceAll("[^a-z0-9]", "");
        if (extension.isEmpty() || extension.length() > 5) extension = "img";
        String key = "contacts/" + UUID.randomUUID() + "." + extension;
        Path file = privateDir.resolve(key);
        deleteOnRollback(List.of(file));
        try {
            // Forma hammaga ochiq: spam butun diskni to'ldirib, serverdagi boshqa narsalarni to'xtatib qo'ymasin
            if (Files.getFileStore(privateDir).getUsableSpace() < minFreeBytes) throw new IOException("Diskda joy kam qoldi");
            Files.createDirectories(file.getParent());
            Files.write(file, content);
            return key;
        } catch (IOException e) {
            deleteQuietly(file);
            throw new UncheckedIOException("Faylni saqlab bo'lmadi", e);
        }
    }

    /** Yuborilmay qolgan murojaatning fayli. */
    public void deleteAttachment(String key) { deleteQuietly(attachment(key)); }

    public Path attachment(String key) {
        if (!PRIVATE_KEY.matcher(key).matches()) throw new IllegalArgumentException("Fayl topilmadi.");
        return privateDir.resolve(key);
    }

    /** /media/ dagi suratni nusxalari bilan commit'dan keyin o'chiradi. Boshqa manzillarga (/resources/...) tegmaydi. */
    public void deleteAfterCommit(String url) {
        Matcher m = url == null ? null : PUBLIC_URL.matcher(url);
        if (m == null || !m.matches()) return;
        Path dir = publicDir.resolve(m.group(1));
        List<Path> files = new ArrayList<>(List.of(dir.resolve(m.group(2) + ".jpg")));
        for (int w : WIDTHS) files.add(dir.resolve(m.group(2) + "-w" + w + ".jpg"));
        if (!TransactionSynchronizationManager.isSynchronizationActive()) { files.forEach(MediaStorage::deleteQuietly); return; }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() { files.forEach(MediaStorage::deleteQuietly); }
        });
    }

    private static BufferedImage decode(byte[] content) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            var readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw unreadable();
            ImageReader reader = readers.next();
            try {
                reader.setInput(in);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if ((long) width * height > MAX_PIXELS) throw new IllegalArgumentException("Rasm juda katta: " + width + "×" + height + ".");
                // Katta surat to'liq ochilsa 150 MB gacha xotira oladi, shuning uchun siyraklashtirib o'qiladi
                int step = Math.max(1, Math.max(width, height) / (MAX_SIDE * 3 / 2));
                ImageReadParam param = reader.getDefaultReadParam();
                param.setSourceSubsampling(step, step, 0, 0);
                BufferedImage image = reader.read(0, param);

                ImageFilter rotate = ExifFilterUtils.getFilterForOrientation(Orientation.typeOf(exifOrientation(content)));
                var builder = Thumbnails.of(rotate.apply(image)).imageType(BufferedImage.TYPE_INT_ARGB);
                if (Math.max(image.getWidth(), image.getHeight()) > MAX_SIDE) builder.size(MAX_SIDE, MAX_SIDE); else builder.scale(1);
                return onWhite(builder.asBufferedImage());
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof IllegalArgumentException known && known.getMessage() != null && known.getMessage().startsWith("Rasm")) throw known;
            log.warn("Rasm o'qilmadi: {}", e.toString());
            throw unreadable();
        }
    }

    /**
     * JPEG'dagi EXIF burilish belgisi (1..8), topilmasa 1. ImageIO metama'lumoti ishlatilmaydi:
     * u EXIF birinchi turgan oddiy telefon suratlarida ham xato beradi.
     */
    static int exifOrientation(byte[] jpeg) {
        try {
            ByteBuffer b = ByteBuffer.wrap(jpeg);
            if (b.getShort() != (short) 0xFFD8) return 1;
            while (b.remaining() > 4) {
                int marker = b.getShort() & 0xFFFF, next = b.position() + (b.getShort() & 0xFFFF);
                if (marker == 0xFFE1 && b.getInt(b.position()) == 0x45786966) { // "Exif"
                    int tiff = b.position() + 6;
                    b.order(b.get(tiff) == 'I' ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN);
                    int ifd = tiff + b.getInt(tiff + 4);
                    for (int i = 0, n = b.getShort(ifd) & 0xFFFF; i < n; i++) {
                        int entry = ifd + 2 + i * 12;
                        if (b.getShort(entry) == 0x0112) {
                            int value = b.getShort(entry + 8);
                            return value >= 1 && value <= 8 ? value : 1;
                        }
                    }
                    return 1;
                }
                if (marker == 0xFFDA || marker < 0xFF00) return 1; // surat ma'lumoti boshlandi
                b.position(next);
            }
        } catch (RuntimeException e) {
            log.debug("EXIF o'qilmadi", e);
        }
        return 1;
    }

    private static IllegalArgumentException unreadable() {
        return new IllegalArgumentException("Rasmni o'qib bo'lmadi. JPG, PNG yoki WebP yuboring.");
    }

    /** JPEG'da shaffoflik yo'q: PNG'ning shaffof joyi qora emas, oq bo'lsin. */
    private static BufferedImage onWhite(BufferedImage source) {
        BufferedImage rgb = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        var g = rgb.createGraphics();
        g.drawImage(source, 0, 0, Color.WHITE, null);
        g.dispose();
        return rgb;
    }

    private static void write(BufferedImage image, int width, Path file, List<Path> written) throws IOException {
        written.add(file);
        var builder = Thumbnails.of(image).outputQuality(0.82).outputFormat("jpg");
        if (width < image.getWidth()) builder.width(width); else builder.scale(1);
        try (var out = Files.newOutputStream(file)) { builder.toOutputStream(out); }
    }

    private static void deleteOnRollback(List<Path> files) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) files.forEach(MediaStorage::deleteQuietly);
            }
        });
    }

    private static void deleteQuietly(Path file) {
        try { Files.deleteIfExists(file); } catch (IOException e) { log.warn("Fayl o'chmadi: {}", file, e); }
    }
}
