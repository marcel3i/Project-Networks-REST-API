package aar.rest.infrastructure.web;

import aar.rest.infrastructure.composition.CompositionRoot;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

// Tomcat calls this when the application is deployed and when it is undeployed or stopped.
// - Deploy: CompositionRoot is built right away, so a configuration error shows up now,
//   not on the first request; then the background simulation starts.
// - Undeploy: the background thread is stopped, so no thread of an old version keeps running.
@WebListener
public class AppLifecycleListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent event) {
        CompositionRoot.getAvailabilityScheduler().start();
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        CompositionRoot.getAvailabilityScheduler().stop();
    }
}
