package com.tramvuon.api.analysis;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/analyses")
public class AnalysisController {

    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    /** multipart/form-data: image=@leaf.jpg, deviceId=3 (optional) */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AnalysisResponse create(@AuthenticationPrincipal Integer userId,
                                   @RequestParam("image") MultipartFile image,
                                   @RequestParam(required = false) Integer deviceId) throws IOException {
        if (image.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image is empty");
        }
        String extension = switch (String.valueOf(image.getContentType())) {
            case MediaType.IMAGE_JPEG_VALUE -> "jpg";
            case MediaType.IMAGE_PNG_VALUE -> "png";
            default -> throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Only JPEG or PNG images are allowed");
        };
        return analysisService.analyze(userId, deviceId, image.getBytes(), extension, "upload");
    }

    @GetMapping
    public List<AnalysisResponse> list(@AuthenticationPrincipal Integer userId,
                                       @RequestParam(required = false) Integer deviceId) {
        return analysisService.list(userId, deviceId);
    }

    @GetMapping("/{id}")
    public AnalysisResponse get(@AuthenticationPrincipal Integer userId, @PathVariable Integer id) {
        return analysisService.get(userId, id);
    }

    /** The original photo. The browser must send the token → in React use fetch() + blob, not a plain <img src>. */
    @GetMapping("/{id}/image")
    public ResponseEntity<Resource> image(@AuthenticationPrincipal Integer userId, @PathVariable Integer id) {
        Resource resource = analysisService.image(userId, id);
        MediaType type = MediaTypeFactory.getMediaType(resource).orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok().contentType(type).body(resource);
    }
}
