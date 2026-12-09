
package com.tnbus.controller;

import com.tnbus.service.ScheduleGeneratorService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;

@WebServlet("/internal/schedule-generation")
public class ScheduleGenerationServlet extends HttpServlet {

    private static final ZoneId ZONE =
            ZoneId.of("Asia/Kolkata");

    private static final int GENERATION_DAYS = 90;

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        String expectedToken =
                System.getenv("SCHEDULE_GENERATOR_TOKEN");

        String providedToken =
                request.getHeader("X-Schedule-Token");

        if (expectedToken == null || expectedToken.isBlank()) {
            response.sendError(
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "Schedule generator token is not configured.");
            return;
        }

        if (providedToken == null ||
                !MessageDigest.isEqual(
                        expectedToken.getBytes(StandardCharsets.UTF_8),
                        providedToken.getBytes(StandardCharsets.UTF_8))) {

            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Unauthorized request.");
            return;
        }

        LocalDate today = LocalDate.now(ZONE);
        LocalDate endDate =
                today.plusDays(GENERATION_DAYS - 1);

        try {
            ScheduleGeneratorService generator =
                    new ScheduleGeneratorService();

            int generatedCount =
                    generator.generateSchedules(today, endDate);

            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Cache-Control", "no-store");

            response.getWriter().write(
                    "{\"success\":true,"
                    + "\"generated\":" + generatedCount + ","
                    + "\"startDate\":\"" + today + "\","
                    + "\"endDate\":\"" + endDate + "\"}"
            );

        } catch (SQLException | RuntimeException e) {

            getServletContext().log(
                    "Daily schedule generation failed.", e);

            response.sendError(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Schedule generation failed.");
        }
    }
}
