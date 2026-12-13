package in.anobyt.dataservice.student;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Pricing and categories")
@SecurityRequirements
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ReferenceDataController {

    private final ReferenceDataService referenceData;

    @GetMapping("/categories")
    public List<StudentCategory> categories() {
        return referenceData.activeCategories();
    }

    @GetMapping("/learning-tracks")
    public List<LearningTrack> tracks(@RequestParam(required = false) String category) {
        return referenceData.activeTracks(category);
    }
}
