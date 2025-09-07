package au.edu.rmit.sept.webapp.common.services;

import au.edu.rmit.sept.webapp.common.repositories.TagRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class TagService {

    private final TagRepository repo;

    public TagService(TagRepository repo) {
        this.repo = repo;
    }

    public List<String> getAllForNavbar() {
        List<String> names = repo.findAllNames();
        // Ensure “All” is always first option
        List<String> out = new ArrayList<>();
        out.add("All");
        if (names != null) out.addAll(names);
        return out;
    }
}
