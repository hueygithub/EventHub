
/**
 * Service for handling event and club report submissions.
 * Delegates report persistence to the ReportRepository.
 */
package au.edu.rmit.sept.webapp.common.services;

import au.edu.rmit.sept.webapp.common.repositories.ReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    /* ---------------- Admin: queries and actions ---------------- */

    public int countPendingEventReports() { return reportRepository.countPendingReportsForEvents(); }
    public int countPendingClubReports() { return reportRepository.countPendingReportsForClubs(); }

    public java.util.List<java.util.Map<String,Object>> getPendingEventReports() { return reportRepository.listPendingEventReports(); }
    public java.util.List<java.util.Map<String,Object>> getPendingClubReports() { return reportRepository.listPendingClubReports(); }

    @Transactional
    public void approveEventReport(int reportId, int eventId) { reportRepository.approveEventReport(reportId, eventId); }

    @Transactional
    public void rejectEventReport(int reportId) { reportRepository.rejectEventReport(reportId); }

    @Transactional
    public void approveClubReport(int reportId, int clubId) { reportRepository.approveClubReport(reportId, clubId); }

    @Transactional
    public void rejectClubReport(int reportId) { reportRepository.rejectClubReport(reportId); }
}