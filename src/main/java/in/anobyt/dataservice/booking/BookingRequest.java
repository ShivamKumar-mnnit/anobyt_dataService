package in.anobyt.dataservice.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BookingRequest(@NotBlank String slotId, @Size(max = 1000) String note) {
}
