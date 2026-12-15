package com.tnbus.listener;

import com.tnbus.service.ScheduleGeneratorService;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@WebListener
public class ScheduleGeneratorListener
        implements ServletContextListener {

    private ScheduledExecutorService scheduler;

    private static final ZoneId ZONE =
            ZoneId.of("Asia/Kolkata");

    private static final int GENERATION_DAYS = 365;

    @Override
    public void contextInitialized(ServletContextEvent event) {

        scheduler = Executors.newSingleThreadScheduledExecutor(
                runnable -> {
                    Thread thread = new Thread(
                            runnable,
                            "VazhiGO-Schedule-Generator");
                    thread.setDaemon(true);
                    return thread;
                });

        event.getServletContext().log(
                "VazhiGO Schedule Generator started.");

        // Generate schedules immediately after startup.
        scheduler.execute(() -> generateFutureSchedules(event));

        // Repeat automatically every 24 hours.
        scheduler.scheduleAtFixedRate(
                () -> generateFutureSchedules(event),
                24,
                24,
                TimeUnit.HOURS);
    }

    private void generateFutureSchedules(ServletContextEvent event) {

        LocalDate today = LocalDate.now(ZONE);
        LocalDate endDate = today.plusDays(GENERATION_DAYS - 1);
        try {

            ScheduleGeneratorService generator =
                    new ScheduleGeneratorService();

            int generatedCount =
                    generator.generateSchedules(today, endDate);

            event.getServletContext().log(
                    "VazhiGO Schedule Generator completed. "
                    + "Generated: " + generatedCount
                    + " schedules. Range: "
                    + today + " to " + endDate);

        } catch (SQLException | RuntimeException e) {

            event.getServletContext().log(
                    "VazhiGO Schedule Generator failed.",
                    e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {

        if (scheduler != null) {
            scheduler.shutdown();

            event.getServletContext().log(
                    "VazhiGO Schedule Generator stopped.");
        }
    }
}
