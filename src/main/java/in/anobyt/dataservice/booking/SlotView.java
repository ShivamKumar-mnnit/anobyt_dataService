package in.anobyt.dataservice.booking;

import java.time.Instant;
import java.util.List;

/** A slot as students see it. meetingUrl and note are present only on one's own bookings. */
public record SlotView(String id, String kind, String title, String description, String mentorId, String mentorName,
                       Instant startsAt, Instant endsAt, int durationMinutes, List<String> categoryCodes,
                       BookableSlot.Status status, String meetingUrl, String note) {
}
