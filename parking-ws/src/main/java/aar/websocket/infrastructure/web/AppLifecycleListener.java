package aar.websocket.infrastructure.web;

import aar.websocket.infrastructure.composition.CompositionRoot;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

// Tomcat calls this when the application is deployed and when it is undeployed or stopped.
// - Deploy: CompositionRoot is built right away, so a configuration error shows up now;
//   then the catalogue polling starts.
// - Undeploy: the polling thread is stopped, so no thread of an old version keeps running.
@WebListener
public class AppLifecycleListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent event) {
        CompositionRoot.getCatalogPoller().start();
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        CompositionRoot.getCatalogPoller().stop();
    }
}
