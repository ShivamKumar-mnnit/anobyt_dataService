package in.anobyt.dataservice.files;

import java.util.function.Predicate;
import com.mongodb.client.gridfs.model.GridFSFile;
import in.anobyt.dataservice.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Attachments (screenshots, PDFs, resumes) in MongoDB GridFS. The type is detected from the file's content;
 * the name and type sent by the browser are not trusted.
 */
@Service
@RequiredArgsConstructor
public class FileService {

    private static final int MAX_FILES_PER_USER = 200;

    private final GridFsTemplate gridFs;

    public record StoredFile(String id, String name, String contentType, long size) {
    }

    public StoredFile store(String userId, MultipartFile upload) {
        byte[] content;
        try {
            content = upload.getBytes();
        } catch (IOException e) {
            throw ApiException.badRequest("UPLOAD_FAILED", "The file could not be read");
        }
        String type = detectType(content);
        if (type == null) {
            throw ApiException.badRequest("UNSUPPORTED_FILE_TYPE", "Only PDF, PNG, JPEG and WebP files are allowed");
        }
        if (gridFs.find(Query.query(Criteria.where("metadata.ownerId").is(userId))).into(new ArrayList<>()).size() >= MAX_FILES_PER_USER) {
            throw ApiException.conflict("FILE_LIMIT_REACHED", "You have reached the maximum number of uploaded files");
        }
        String name = safeName(upload.getOriginalFilename());
        Document metadata = new Document("ownerId", userId);
        String id = gridFs.store(new ByteArrayInputStream(content), name, type, metadata).toHexString();
        return new StoredFile(id, name, type, content.length);
    }

    /** {@code staffAccess}: may the caller see files of this owner? Mentors and administrators need what students attached. */
    public GridFsResource load(String id, String userId, Predicate<String> staffAccess) {
        GridFSFile file = gridFs.findOne(Query.query(Criteria.where("_id").is(id)));
        if (file == null || !(isOwner(file, userId) || file.getMetadata() != null && staffAccess.test(file.getMetadata().getString("ownerId")))) {
            throw ApiException.notFound("FILE_NOT_FOUND", "File not found");
        }
        return gridFs.getResource(file);
    }

    /** Prevents attaching somebody else's file to one's own record. */
    public void requireOwned(List<String> ids, String userId) {
        if (ids == null) {
            return;
        }
        for (String id : ids) {
            GridFSFile file = gridFs.findOne(Query.query(Criteria.where("_id").is(id)));
            if (file == null || !isOwner(file, userId)) {
                throw ApiException.badRequest("UNKNOWN_FILE", "Unknown attachment: " + id);
            }
        }
    }

    private static boolean isOwner(GridFSFile file, String userId) {
        return file.getMetadata() != null && userId.equals(file.getMetadata().getString("ownerId"));
    }

    static String detectType(byte[] c) {
        if (startsWith(c, "%PDF-".getBytes(StandardCharsets.US_ASCII))) {
            return "application/pdf";
        }
        if (startsWith(c, new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A})) {
            return "image/png";
        }
        if (startsWith(c, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})) {
            return "image/jpeg";
        }
        if (c.length > 12 && startsWith(c, "RIFF".getBytes(StandardCharsets.US_ASCII))
                && new String(c, 8, 4, StandardCharsets.US_ASCII).equals("WEBP")) {
            return "image/webp";
        }
        return null;
    }

    private static boolean startsWith(byte[] content, byte[] prefix) {
        return content.length >= prefix.length && Arrays.equals(Arrays.copyOf(content, prefix.length), prefix);
    }

    private static String safeName(String name) {
        if (name == null || name.isBlank()) {
            return "file";
        }
        String clean = name.replaceAll("[^A-Za-z0-9._-]", "_");
        return clean.substring(Math.max(0, clean.length() - 100));
    }
}
