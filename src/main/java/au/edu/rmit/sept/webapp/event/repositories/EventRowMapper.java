package au.edu.rmit.sept.webapp.event.repositories;

import au.edu.rmit.sept.webapp.event.models.EventModel;
import au.edu.rmit.sept.webapp.event.models.EventStatusModel;
import org.springframework.jdbc.core.RowMapper;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

// test
// Map each event to a row and return it using rowmapper
public class EventRowMapper implements RowMapper<EventModel> {
    @Override
    public EventModel mapRow(ResultSet rs, int rowNum) throws SQLException {
        EventModel e = new EventModel();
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
        EventStatusModel status = (statusStr == null)
                ? EventStatusModel.ACTIVE
                : EventStatusModel.valueOf(statusStr.toUpperCase());
        e.setStatus(status);

        e.setImageUrl(rs.getString("ImageUrl"));
        // Map ticket quantity if present
        try {
            int qty = rs.getInt("Quantity");
            if (!rs.wasNull()) e.setQuantity(qty);
        } catch (Exception ignore) {}
        return e;
    }
}
