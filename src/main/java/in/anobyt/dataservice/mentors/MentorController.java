package in.anobyt.dataservice.mentors;

import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Mentors")
@RestController
@RequiredArgsConstructor
public class MentorController {

    private final MentorService service;

    @GetMapping("/api/v1/mentors")
    public List<MentorService.PublicMentor> list(@RequestParam(required = false) String category) {
        return service.publicList(category);
    }

    @GetMapping("/api/v1/mentors/{id}")
    public MentorService.PublicMentor get(@PathVariable String id) {
        return service.publicProfile(id);
    }

    @GetMapping("/api/v1/mentor/me")
    public Mentor me(AuthUser user) {
        return service.require(user);
    }
}
