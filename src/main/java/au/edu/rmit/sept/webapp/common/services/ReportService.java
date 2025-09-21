
/**
 * Service for handling event and club report submissions.
 * Delegates report persistence to the ReportRepository.
 */
package au.edu.rmit.sept.webapp.common.services;

import au.edu.rmit.sept.webapp.common.repositories.ReportRepository;
import org.springframework.stereotype.Service;

@Service
public class ReportService {
    private final ReportRepository reportRepository;


    /**
     * Constructs a ReportService with the required ReportRepository.
     * @param reportRepository Repository for persisting reports
     */
    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }


    /**
     * Submits a report for an event.
     * @param eventId Event ID being reported
     * @param userId User ID submitting the report
     * @param reason Reason for reporting
     */
    public void reportEvent(int eventId, Long userId, String reason) {
        reportRepository.reportEvent(eventId, userId, reason);
    }


    /**
     * Submits a report for a club.
     * @param clubId Club ID being reported
     * @param userId User ID submitting the report
     * @param reason Reason for reporting
     */
    public void reportClub(int clubId, Long userId, String reason) {
        reportRepository.reportClub(clubId, userId, reason);
    }
}