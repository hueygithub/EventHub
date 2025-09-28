// src/main/java/au/edu/rmit/sept/webapp/user/services/AvatarLibraryService.java
package au.edu.rmit.sept.webapp.user.services;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class AvatarLibraryService {

    private final LinkedHashSet<String> icons = new LinkedHashSet<>();

    public AvatarLibraryService(ResourcePatternResolver rpr) throws IOException {
        // Scan classpath static folder
        Resource[] res = rpr.getResources("classpath:/static/images/profile-icons/*.*");

        // Build URL paths that the browser can use, e.g. /images/profile-icons/cat.png
        icons.addAll(Stream.of(res)
                .map(r -> safeFilename(r.getFilename()))
                .filter(Objects::nonNull)
                .filter(fn -> fn.matches("(?i).*\\.(png|jpe?g|svg|webp)$"))
                .map(fn -> "/images/profile-icons/" + fn)
                .collect(Collectors.toCollection(LinkedHashSet::new)));
    }

    // Prevent weird filenames / nulls
    private String safeFilename(String fn) {
        if (fn == null) return null;
        // super simple: reject any pathy strings
        if (fn.contains("/") || fn.contains("\\") || fn.contains("..")) return null;
        return fn;
    }

    public List<String> all() { return new ArrayList<>(icons); }

    public boolean isAllowedIcon(String urlPath) {
        return icons.contains(urlPath);
    }
}
