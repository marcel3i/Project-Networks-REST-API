package aar.rest.infrastructure.persistence;

import aar.rest.domain.Zone;
import aar.rest.domain.ZoneRepository;

import java.util.List;

// Zones are predefined and never change, so a plain immutable list is enough (no locking needed)
public final class InMemoryZoneRepository implements ZoneRepository {

    private final List<Zone> zones;

    public InMemoryZoneRepository(List<Zone> zones) {
        this.zones = List.copyOf(zones);
    }

    @Override
    public List<Zone> findAll() {
        return zones;
    }

    @Override
    public boolean exists(String zoneId) {
        for (Zone zone : zones) {
            if (zone.id().equals(zoneId)) {
                return true;
            }
        }
        return false;
    }
}
