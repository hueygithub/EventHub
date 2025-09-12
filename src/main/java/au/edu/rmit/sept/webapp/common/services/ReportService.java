package au.edu.rmit.sept.webapp.common.services;

import au.edu.rmit.sept.webapp.common.repositories.ReportRepository;
import org.springframework.stereotype.Service;

@Service
public class ReportService {
    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    public void reportEvent(int eventId, Integer userId, String reason) {
        reportRepository.reportEvent(eventId, userId, reason);
    }
}