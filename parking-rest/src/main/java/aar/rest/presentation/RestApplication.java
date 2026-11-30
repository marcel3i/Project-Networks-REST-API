package aar.rest.presentation;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

// Every REST resource of the app is served under /parking-rest/api
@ApplicationPath("/api")
public class RestApplication extends Application {
}
