package au.edu.rmit.sept.webapp.common.services;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class DetoxifyServiceTest {

    @Autowired
    DetoxifyService detoxifyService;

    @Test
    public void testToxicCategory() {
        String toxicText = "You are an idiot!";
        String result = detoxifyService.getToxicCategory(toxicText);
        System.out.println("Toxic category: " + result);
        // Optionally, assert result is not null
    }
}