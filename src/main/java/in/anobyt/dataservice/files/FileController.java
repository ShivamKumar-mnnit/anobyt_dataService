package in.anobyt.dataservice.files;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.mentors.MentorService;
import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Files")
@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService service;
    private final MentorService mentorService;
    private final AdminScope scope;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FileService.StoredFile upload(AuthUser user, @RequestPart("file") MultipartFile file) {
        return service.store(user.id(), file);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Resource> download(AuthUser user, @PathVariable String id) {
        boolean mentor = mentorService.findActive(user).isPresent();
        GridFsResource file = service.load(id, user.id(), owner -> mentor || user.isAdmin() && scope.canSeeStudent(owner));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.getFilename()).build().toString())
                .body(file);
    }
}
