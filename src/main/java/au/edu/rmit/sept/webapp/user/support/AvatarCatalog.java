package au.edu.rmit.sept.webapp.user.support;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/** Discovers preset avatars under /static/images/profile-icons and exposes their public web paths. */
@Component
public class AvatarCatalog {
    private final List<String> avatars;

    public AvatarCatalog() throws IOException {
        PathMatchingResourcePatternResolver r = new PathMatchingResourcePatternResolver();
        List<String> acc = new ArrayList<>();
        for (String ext : List.of("png", "jpg", "jpeg")) {
            for (Resource res : r.getResources("classpath:/static/images/profile-icons/*." + ext)) {
                String fn = Objects.requireNonNull(res.getFilename());
                acc.add("/images/profile-icons/" + fn);
            }
        }
        this.avatars = acc.stream().distinct().sorted().collect(Collectors.toUnmodifiableList());
    }

    public List<String> all() { return avatars; }

    public boolean isAllowed(String webPath) {
        return webPath != null && avatars.contains(webPath);
    }
}
