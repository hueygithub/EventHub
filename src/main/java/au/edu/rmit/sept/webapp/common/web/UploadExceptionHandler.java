package au.edu.rmit.sept.webapp.common.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice(annotations = Controller.class)
public class UploadExceptionHandler {
    @ExceptionHandler({ MaxUploadSizeExceededException.class, MultipartException.class })
    public String handleUploadErrors(HttpServletRequest req, RedirectAttributes ra) {
        ra.addFlashAttribute("error", "Upload failed. Ensure images are valid and under 50MB.");
        String referer = req.getHeader("Referer");
        return (referer != null && !referer.isBlank()) ? "redirect:" + referer : "redirect:/";
    }
}