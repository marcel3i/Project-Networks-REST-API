package aar.rest.domain;

import java.util.List;

public interface ZoneRepository {

    List<Zone> findAll();

    boolean exists(String zoneId);
}
