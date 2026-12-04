package com.club.service.impl;

import static com.club.util.Rules.require;

import com.club.entity.FileRecord;
import com.club.mapper.FileRecordMapper;
import com.club.util.ClubTime;
import com.club.util.UserContext;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class UploadService {
    private static final long MB = 1024 * 1024;
    private static final Set<String> IMAGE_TYPES = Set.of("avatar", "logo", "cover", "photo");
    private static final Set<String> IMAGES = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final Set<String> PLANS = Set.of("pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "zip", "rar");
    private static final Set<String> OTHER = Set.of("txt", "csv", "md", "json", "mp3", "mp4");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyyMM");

    private final Path root;
    private final FileRecordMapper records;

    public UploadService(@Value("${upload.dir}") String uploadDir, FileRecordMapper records) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
        this.records = records;
    }

    public Map<String, Object> upload(MultipartFile file, String bizType) throws IOException {
        require(file != null && !file.isEmpty(), "请选择文件");
        boolean image = IMAGE_TYPES.contains(bizType);
        boolean plan = "plan".equals(bizType);
        require(image || plan || "other".equals(bizType), "文件用途无效");
        String name = file.getOriginalFilename();
        require(name != null && !name.isBlank(), "文件名不能为空");
        name = name.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        require(name.length() <= 255, "文件名不能超过 255 字");
        int dot = name.lastIndexOf('.');
        String extension = dot < 1 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
        boolean allowed = image ? IMAGES.contains(extension) : plan ? PLANS.contains(extension)
                : IMAGES.contains(extension) || PLANS.contains(extension) || OTHER.contains(extension);
        require(allowed, "不支持该文件格式");
        require(file.getSize() <= (image ? 5 : 20) * MB, image ? "图片大小不能超过 5MB" : "文件大小不能超过 20MB");

        String relative = bizType + "/" + ClubTime.now().format(MONTH) + "/" + UUID.randomUUID() + "." + extension;
        Path path = root.resolve(relative);
        Files.createDirectories(path.getParent());
        try {
            file.transferTo(path);
            FileRecord record = new FileRecord();
            record.setOriginalName(name);
            record.setUrl("/files/" + relative);
            record.setSize(file.getSize());
            String contentType = file.getContentType();
            record.setContentType(contentType != null && contentType.length() <= 100 ? contentType : null);
            record.setBizType(bizType);
            record.setUploaderId(UserContext.id());
            records.insert(record);
            return Map.of("url", record.getUrl(), "name", name, "size", file.getSize());
        } catch (RuntimeException | IOException error) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException cleanupError) {
                error.addSuppressed(cleanupError);
            }
            throw error;
        }
    }
}
