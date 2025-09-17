package au.edu.rmit.sept.webapp.common.services;

import au.edu.rmit.sept.webapp.common.repositories.ReportRepository;
import org.springframework.stereotype.Service;

@Service
public class ReportService {
    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    public void reportEvent(int eventId, Long userId, String reason) {
        reportRepository.reportEvent(eventId, userId, reason);
    }

    // Add this method for club reports
    public void reportClub(int clubId, Long userId, String reason) {
        reportRepository.reportClub(clubId, userId, reason);
    }
}