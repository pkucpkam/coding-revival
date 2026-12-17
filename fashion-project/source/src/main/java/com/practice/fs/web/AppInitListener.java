package com.practice.fs.web;

import com.practice.ebaf.db.TxAuditGuard;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;

/**
 * Khởi tạo H2 DB2 mode, schema 24 bảng FS_* và seed data khi Tomcat khởi động.
 */
@WebListener
public class AppInitListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            AppContext.initDefault();
            int tables = AppContext.countFsTables();
            sce.getServletContext().log("[e-BAF FS] Initialized H2 MODE=DB2 with " + tables + " FS_* tables.");
        } finally {
            TxAuditGuard.clearThread();
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver driver = drivers.nextElement();
            if (driver.getClass().getClassLoader() == cl) {
                try {
                    DriverManager.deregisterDriver(driver);
                } catch (SQLException e) {
                    sce.getServletContext().log("[e-BAF FS] Failed to deregister JDBC driver: " + driver, e);
                }
            }
        }
        sce.getServletContext().log("[e-BAF FS] Web context destroyed cleanly.");
    }
}
