package aar.rest.application;

import aar.rest.domain.Zone;
import aar.rest.domain.ZoneRepository;

import java.util.List;

public final class ZoneService {

    private final ZoneRepository zoneRepository;

    public ZoneService(ZoneRepository zoneRepository) {
        this.zoneRepository = zoneRepository;
    }

    public List<Zone> getAll() {
        return zoneRepository.findAll();
    }
}
