package au.edu.rmit.sept.webapp.event.controllers;

import au.edu.rmit.sept.webapp.common.repositories.ImageRepository;
import au.edu.rmit.sept.webapp.common.services.CommentUserReportService;
import au.edu.rmit.sept.webapp.common.services.ModerationService;
import au.edu.rmit.sept.webapp.event.repositories.EventReadRepository;
import au.edu.rmit.sept.webapp.event.repositories.FeedbackRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/events")
public class EventGalleryController {

    private final ImageRepository imageRepository;
    private final FeedbackRepository feedbackRepository;
    private final EventReadRepository eventReadRepository;
    private final CommentUserReportService cuReportService;
    private final JdbcTemplate jdbc;
    private final ModerationService moderationService;

    public EventGalleryController(ImageRepository imageRepository,
                                  FeedbackRepository feedbackRepository,
                                  EventReadRepository eventReadRepository,
                                  CommentUserReportService cuReportService,
                                  JdbcTemplate jdbc,
                                  ModerationService moderationService) {
        this.imageRepository = imageRepository;
        this.feedbackRepository = feedbackRepository;
        this.eventReadRepository = eventReadRepository;
        this.cuReportService = cuReportService;
        this.jdbc = jdbc;
        this.moderationService = moderationService;
    }

    @GetMapping("/{eventId}/gallery")
    public String viewGallery(@PathVariable int eventId, Model model, HttpSession session, RedirectAttributes ra) {
        try {
            var e = eventReadRepository.getEventBasic(eventId);

            var ids = imageRepository.findVisibleImageIdsByEvent(eventId);
            List<String> imageUrls = new ArrayList<>(ids != null ? ids.size() : 0);
            if (ids != null) for (Long id : ids) imageUrls.add("/events/" + eventId + "/images/" + id);

            var comments = feedbackRepository.listByEvent(eventId);
            if (comments == null) comments = java.util.List.of();

            Long userId = getUserId(session);
            boolean isOrganizer = (userId != null) && eventReadRepository.isUserOrganizerForEvent(userId, eventId);

            model.addAttribute("eventId", eventId);
            model.addAttribute("eventName", e.name());
            model.addAttribute("eventDate", e.date() != null
                    ? e.date().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"))
                    : "Date not available");
            model.addAttribute("images", imageUrls);

            List<Map<String, Object>> imageList = new ArrayList<>(ids != null ? ids.size() : 0);
            if (ids != null) {
                for (Long id : ids) {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", id);
                    m.put("url", "/events/" + eventId + "/images/" + id);
                    imageList.add(m);
                }
            }
            model.addAttribute("imageList", imageList);
            model.addAttribute("comments", comments);
            model.addAttribute("commentCount", comments.size());
            model.addAttribute("isOrganizer", isOrganizer);
            model.addAttribute("userId", userId);
            return "event/gallery";
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "Unable to load this gallery.");
            return "redirect:/";
        }
    }

    @PostMapping("/{eventId}/gallery/report/comment")
    public String reportComment(@PathVariable int eventId,
                                @RequestParam("commentId") int commentId,
                                @RequestParam("reason") String reason,
                                HttpSession session,
                                RedirectAttributes ra) {
        Long userId = getUserId(session);
        if (userId == null) return "redirect:/login";

        String r = reason == null ? "" : reason.trim();
        if (r.isEmpty()) {
            ra.addFlashAttribute("error", "Reason is required.");
            return "redirect:/events/" + eventId + "/gallery";
        }

        cuReportService.reportComment(eventId, commentId, userId, r);
        ra.addFlashAttribute("message", "Report submitted.");
        return "redirect:/events/" + eventId + "/gallery";
    }

    @PostMapping("/{eventId}/gallery/report/user")
    public String reportUser(@PathVariable int eventId,
                             @RequestParam("targetUserId") long targetUserId,
                             @RequestParam("reason") String reason,
                             HttpSession session,
                             RedirectAttributes ra) {
        Long userId = getUserId(session);
        if (userId == null) return "redirect:/login";

        String r = reason == null ? "" : reason.trim();
        if (r.isEmpty()) {
            ra.addFlashAttribute("error", "Reason is required.");
            return "redirect:/events/" + eventId + "/gallery";
        }

        cuReportService.reportUser(targetUserId, userId, r);
        ra.addFlashAttribute("message", "Report submitted.");
        return "redirect:/events/" + eventId + "/gallery";
    }

    @GetMapping("/{eventId}/images/{imageId}")
    public ResponseEntity<?> streamImage(@PathVariable int eventId, @PathVariable long imageId) {
        try {
            if (!imageRepository.imageBelongsToEvent(imageId, eventId)) {
                return ResponseEntity.notFound().build();
            }
            byte[] bytes = imageRepository.fetchImageBytes(imageId);
            if (bytes == null || bytes.length == 0) return ResponseEntity.notFound().build();

            return ResponseEntity.ok()
                    .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                    .contentType(sniffContentType(bytes))
                    .body(new ByteArrayResource(bytes));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Failed to load image");
        }
    }

    @PostMapping(value = "/{eventId}/gallery/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String addPhotos(@PathVariable int eventId,
                            @RequestParam("photos") MultipartFile[] photos,
                            HttpSession session,
                            RedirectAttributes ra) {
        Long userId = getUserId(session);
        if (userId == null) return "redirect:/login";

        if (!eventReadRepository.isUserOrganizerForEvent(userId, eventId)) {
            ra.addFlashAttribute("error", "Only organizers can add images.");
            return "redirect:/events/" + eventId + "/gallery";
        }

        try {
            List<byte[]> toInsert = new ArrayList<>();
            if (photos != null) {
                for (MultipartFile f : photos) {
                    if (f == null || f.isEmpty()) continue;

                    String ct = f.getContentType();
                    if (!isSupportedImageContentType(ct)) {
                        ra.addFlashAttribute("error", "Unsupported file: " + safe(f.getOriginalFilename()));
                        continue;
                    }
                    if (f.getSize() > 50L * 1024 * 1024) {
                        ra.addFlashAttribute("error", "File too large (max 50MB): " + safe(f.getOriginalFilename()));
                        continue;
                    }
                    toInsert.add(f.getBytes());
                }
            }

            if (toInsert.isEmpty()) {
                ra.addFlashAttribute("error", "No valid images to upload.");
            } else {
                imageRepository.batchInsertEventImages(eventId, toInsert);
                ra.addFlashAttribute("message", "Images added successfully.");
            }
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Upload failed.");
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
        if (userId == null) return "redirect:/login";

        try {
            int r = rating == null ? 3 : Math.max(1, Math.min(5, rating));
            String c = content == null ? "" : content.trim();

            if (c.isEmpty()) {
                ra.addFlashAttribute("error", "Comment cannot be empty.");
                return "redirect:/events/" + eventId + "/gallery";
            }

            // 🔎 AI moderation BEFORE saving — early return if blocked
            var decision = moderationService.check(c);
            System.out.printf("[moderation] event=%d flagged=%s score=%.4f model=%s%n",
                    eventId, decision.flagged(), decision.score(), decision.model());

            if (decision.flagged()) {
                ra.addFlashAttribute("moderationBlocked", true);
                ra.addFlashAttribute("moderationMsg",
                        "Your comment seems inappropriate and was blocked. Please rephrase and try again.");
                ra.addFlashAttribute("lastAttemptedComment", c);
                return "redirect:/events/" + eventId + "/gallery";
            }

            
            feedbackRepository.addFeedback(eventId, userId, r, c);
            ra.addFlashAttribute("message", "Comment posted.");

        } catch (Exception e) {
            ra.addFlashAttribute("error", "Failed to post comment.");
        }
        return "redirect:/events/" + eventId + "/gallery";
    }

    @PostMapping("/{eventId}/images/{imageId}/delete")
    public String deleteImage(@PathVariable int eventId,
                              @PathVariable long imageId,
                              HttpSession session,
                              RedirectAttributes ra) {
        Long userId = getUserId(session);
        if (userId == null) return "redirect:/login";

        if (!eventReadRepository.isUserOrganizerForEvent(userId, eventId)) {
            ra.addFlashAttribute("error", "Only organizers can delete images.");
            return "redirect:/events/" + eventId + "/gallery";
        }

        try {
            if (!imageRepository.imageBelongsToEvent(imageId, eventId)) {
                ra.addFlashAttribute("error", "Image not found.");
                return "redirect:/events/" + eventId + "/gallery";
            }
            int affected = imageRepository.deleteImage(imageId, eventId);
            if (affected > 0) {
                ra.addFlashAttribute("message", "Image deleted.");
            } else {
                ra.addFlashAttribute("error", "Failed to delete image.");
            }
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Failed to delete image.");
        }
        return "redirect:/events/" + eventId + "/gallery";
    }

    private Long getUserId(HttpSession session) {
        Object o = session.getAttribute("userId");
        return (o instanceof Number n) ? n.longValue() : null;
    }

    private static boolean isSupportedImageContentType(String ct) {
        if (ct == null) return false;
        return ct.toLowerCase().startsWith("image/");
    }

    private static String safe(String s) {
        return s == null ? "" : StringUtils.cleanPath(s);
    }

    private static MediaType sniffContentType(byte[] b) {
        if (b.length >= 4) {
            if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8) return MediaType.IMAGE_JPEG;
            if ((b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47) return MediaType.IMAGE_PNG;
            if (b[0] == 'G' && b[1] == 'I' && b[2] == 'F') return MediaType.IMAGE_GIF;
            if (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F') return MediaType.parseMediaType("image/webp");
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}