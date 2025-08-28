package au.edu.rmit.sept.webapp.event.repositories;

import au.edu.rmit.sept.webapp.event.models.Event;
import au.edu.rmit.sept.webapp.event.models.EventStatus;
import org.springframework.jdbc.core.RowMapper;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

// Map each event to a row and return it using rowmapper
public class EventRowMapper implements RowMapper<Event> {
    @Override
    public Event mapRow(ResultSet rs, int rowNum) throws SQLException {
        Event e = new Event();
        e.setEventId(rs.getInt("EventID"));
        e.setOrganiser(rs.getInt("Organiser"));
        e.setName(rs.getString("Name"));
        e.setDescription(rs.getString("Description"));

        LocalDateTime dt = rs.getTimestamp("Date").toLocalDateTime();
        e.setDate(dt);

        e.setLocation(rs.getString("Location"));

        Object capObj = rs.getObject("Capacity");
        e.setCapacity(capObj == null ? null : ((Number) capObj).intValue());

        BigDecimal price = rs.getBigDecimal("Price");
        e.setPrice(price == null ? BigDecimal.ZERO : price);

        String statusStr = rs.getString("Status");
        EventStatus status = (statusStr == null)
                ? EventStatus.ACTIVE
                : EventStatus.valueOf(statusStr.toUpperCase());
        e.setStatus(status);

        e.setImageUrl(rs.getString("ImageUrl"));


        return e;
    }
}
