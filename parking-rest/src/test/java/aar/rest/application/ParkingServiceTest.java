package aar.rest.application;

import aar.rest.domain.InvalidParkingException;
import aar.rest.domain.Zone;
import aar.rest.infrastructure.persistence.InMemoryParkingRepository;
import aar.rest.infrastructure.persistence.InMemoryZoneRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParkingServiceTest {

    private final ParkingService service = new ParkingService(
            new InMemoryParkingRepository(),
            new InMemoryZoneRepository(List.of(new Zone("NORTH", "North"))),
            Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC));

    @Test
    void registersParkingInKnownZone() {
        service.register("Campus", "NORTH", 100);

        assertEquals(1, service.getAll().size());
    }

    @Test
    void rejectsUnknownZone() {
        assertThrows(InvalidParkingException.class, () -> service.register("Campus", "MARS", 100));
    }

    @Test
    void missingParkingIsReportedAsNotFound() {
        assertThrows(ParkingNotFoundException.class, () -> service.getById(99));
        assertThrows(ParkingNotFoundException.class, () -> service.delete(99));
    }
}
