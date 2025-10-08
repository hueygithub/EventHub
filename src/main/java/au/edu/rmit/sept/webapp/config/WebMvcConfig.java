package au.edu.rmit.sept.webapp.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Serve uploaded past gallery images
        Path uploadDir = Paths.get("uploads/past-gallery");
        String location = uploadDir.toFile().getAbsolutePath() + "/";
        registry.addResourceHandler("/media/past-gallery/**")
                .addResourceLocations("file:" + location)
                .setCachePeriod(3600);
    }
}