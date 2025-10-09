package au.edu.rmit.sept.webapp.event.controllers;

import au.edu.rmit.sept.webapp.common.repositories.ImageRepository;
import au.edu.rmit.sept.webapp.event.repositories.EventReadRepository;
import au.edu.rmit.sept.webapp.event.repositories.FeedbackRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/events")
public class EventGalleryController {

    private final ImageRepository imageRepository;
    private final FeedbackRepository feedbackRepository;
    private final EventReadRepository eventReadRepository;

    public EventGalleryController(ImageRepository imageRepository,
                                  FeedbackRepository feedbackRepository,
                                  EventReadRepository eventReadRepository) {
        this.imageRepository = imageRepository;
        this.feedbackRepository = feedbackRepository;
        this.eventReadRepository = eventReadRepository;
    }

    @GetMapping("/{eventId}/gallery")
    public String viewGallery(@PathVariable int eventId, Model model, HttpSession session) {
        // Event basic info
        EventReadRepository.EventBasic e = eventReadRepository.getEventBasic(eventId);

        // Images as URLs to streaming endpoint
        List<Long> ids = imageRepository.findVisibleImageIdsByEvent(eventId);
        List<String> imageUrls = new ArrayList<>(ids.size());
        for (Long id : ids) {
            imageUrls.add("/events/" + eventId + "/images/" + id);
        }

        // Comments
        var comments = feedbackRepository.listByEvent(eventId);

        // Organizer?
        Long userId = getUserId(session);
        boolean isOrganizer = (userId != null) && eventReadRepository.isUserOrganizerForEvent(userId, eventId);

        model.addAttribute("eventId", eventId);
        model.addAttribute("eventName", e.name());
        model.addAttribute("eventDate", e.date().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")));
        model.addAttribute("images", imageUrls);
        model.addAttribute("comments", comments);
        model.addAttribute("isOrganizer", isOrganizer);
        model.addAttribute("userId", userId);

        return "event/gallery";
    }

    @GetMapping("/{eventId}/images/{imageId}")
    public ResponseEntity<?> streamImage(@PathVariable int eventId, @PathVariable long imageId) {
        try {
            if (!imageRepository.imageBelongsToEvent(imageId, eventId)) {
                return ResponseEntity.notFound().build();
            }
            byte[] bytes = imageRepository.fetchImageBytes(imageId);
            if (bytes == null || bytes.length == 0) {
                return ResponseEntity.notFound().build();
            }
            MediaType type = sniffContentType(bytes);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                    .contentType(type)
                    .body(new ByteArrayResource(bytes));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Failed to load image");
        }
    }

    @PostMapping("/{eventId}/gallery/photos")
    public String addPhotos(@PathVariable int eventId,
                            @RequestParam("photos") List<MultipartFile> photos,
                            HttpSession session,
                            RedirectAttributes ra) {
        Long userId = getUserId(session);
        if (userId == null) {
            return "redirect:/login";
        }
        if (!eventReadRepository.isUserOrganizerForEvent(userId, eventId)) {
            ra.addFlashAttribute("error", "Only organizers can add photos.");
            return "redirect:/events/" + eventId + "/gallery";
        }
        try {
            List<byte[]> toInsert = new ArrayList<>();
            for (MultipartFile f : photos) {
                if (f == null || f.isEmpty()) continue;
                if (!isSupportedImageContentType(f.getContentType())) {
                    ra.addFlashAttribute("error", "Unsupported file type: " + safeContentType(f.getContentType()));
                    continue;
                }
                // 5MB enforced by Spring config; add explicit check as well
                if (f.getSize() > (5L * 1024 * 1024)) {
                    ra.addFlashAttribute("error", "File too large (max 5MB): " + StringUtils.cleanPath(f.getOriginalFilename()));
                    continue;
                }
                toInsert.add(f.getBytes());
            }
            if (!toInsert.isEmpty()) {
                imageRepository.batchInsertEventImages(eventId, toInsert);
                ra.addFlashAttribute("message", "Photos added successfully.");
            } else {
                ra.addFlashAttribute("error", "No valid photos to upload.");
            }
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "Failed to upload photos. Please try again.");
        }
        return "redirect:/events/" + eventId + "/gallery";
    }

    @PostMapping("/{eventId}/gallery/comment")
    public String addComment(@PathVariable int eventId,
                             @RequestParam("rating") Integer rating,
                             @RequestParam("content") String content,
                             HttpSession session,
                             RedirectAttributes ra) {
        Long userId = getUserId(session);
        if (userId == null) {
            return "redirect:/login";
        }
        try {
            int r = (rating == null) ? 3 : rating;
            if (r < 1) r = 1;
            if (r > 5) r = 5;
            String c = content == null ? "" : content.trim();
            if (c.isEmpty()) {
                ra.addFlashAttribute("error", "Comment cannot be empty.");
                return "redirect:/events/" + eventId + "/gallery";
            }
            feedbackRepository.addFeedback(eventId, userId, r, c);
            ra.addFlashAttribute("message", "Comment posted.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Failed to post comment.");
        }
        return "redirect:/events/" + eventId + "/gallery";
    }

    private Long getUserId(HttpSession session) {
        Object o = session.getAttribute("userId");
        if (o instanceof Number n) return n.longValue();
        return null;
    }

    private static boolean isSupportedImageContentType(String ct) {
        if (ct == null) return false;
        return ct.equalsIgnoreCase(MediaType.IMAGE_JPEG_VALUE)
            || ct.equalsIgnoreCase(MediaType.IMAGE_PNG_VALUE)
            || ct.equalsIgnoreCase(MediaType.IMAGE_GIF_VALUE)
            || ct.equalsIgnoreCase("image/webp");
    }

    private static String safeContentType(String ct) {
        return ct == null ? "unknown" : ct;
    }

    // Simple magic-bytes sniffing for common formats
    private static MediaType sniffContentType(byte[] bytes) {
        if (bytes.length >= 8) {
            // PNG: 89 50 4E 47 0D 0A 1A 0A
            if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47) {
                return MediaType.IMAGE_PNG;
            }
            // JPEG: FF D8 ... FF D9
            if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8) {
                return MediaType.IMAGE_JPEG;
            }
            // GIF: GIF87a or GIF89a
            if (bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F') {
                return MediaType.IMAGE_GIF;
            }
            // WEBP: "RIFF"...."WEBP"
            if (bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F') {
                return MediaType.parseMediaType("image/webp");
            }
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}