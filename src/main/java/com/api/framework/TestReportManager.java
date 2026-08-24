package com.api.framework;

import io.restassured.response.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.*;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * TestReportManager - Centralized logging and reporting for API tests.
 * 
 * Purpose:
 * --------
 * Tests need visible evidence of what happened for debugging and compliance.
 * Without centralized logging/reporting:
 * - Hard to debug failed tests (no request/response captured)
 * - No audit trail for regulatory requirements
 * - Logs scattered across multiple files
 * - Difficult to correlate test failure to specific request
 * - CI/CD logs contain unstructured noise
 * 
 * With Centralized Reporting:
 * - Every request/response automatically logged with full details
 * - Structured logs for CI/CD parsing
 * - HTML reports generated from test runs
 * - Evidence files created (screenshots, JSON exports, etc.)
 * - Clear test execution timeline
 * 
 * Benefits:
 * 1. Debugging: See exactly what request was sent and what response received
 * 2. Compliance: Audit trail of all API interactions
 * 3. Maintenance: Understand test flow from logs
 * 4. CI/CD: Structured logs for automated parsing and alerts
 * 5. Reporting: HTML reports for stakeholders
 * 
 * Design Pattern: Utility/Singleton Pattern
 * - All methods static
 * - Centralizes evidence collection
 * - Thread-safe static initialization
 * 
 * When This Is Used:
 * - Every test execution generates logs/reports
 * - ResponseHandler logs all requests/responses
 * - Custom sections for test flow
 * - Evidence files for artifacts
 * 
 * Real-World Scenario:
 * Production test fails: "User creation failed"
 * Without logging: "Which API? What error? Can't tell"
 * With logging: "POST /users failed with 500, body: {...}, response: {...}"
 * Then: "Ah, database connection issue! Contact DBA"
 * 
 * Interview Context:
 * Q: "How do you maintain visibility into test execution?"
 * A: "TestReportManager centralizes all logging and reporting.
 *     Every request/response is logged with full details.
 *     Evidence files are collected in structured directory.
 *     HTML reports generated for stakeholders.
 *     Makes debugging failed tests quick and reliable."
 */
public class TestReportManager {
    
    private static final Logger logger = LoggerFactory.getLogger(TestReportManager.class);
    
    // Directory for test evidence (logs, HTML reports, etc.)
    private static final String EVIDENCE_DIR = "test-evidence";
    private static final String REPORTS_DIR = EVIDENCE_DIR + "/reports";
    private static final String LOGS_DIR = EVIDENCE_DIR + "/logs";
    private static final String DATA_DIR = EVIDENCE_DIR + "/data";
    
    // Timestamp format for filenames
    private static final SimpleDateFormat TIMESTAMP_FORMAT = 
        new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss-SSS");
    
    // Test execution tracking
    private static final ThreadLocal<TestExecutionContext> testContext = 
        ThreadLocal.withInitial(TestExecutionContext::new);
    
    /**
     * Initialize directories and prepare for test execution.
     * 
     * Should be called in @BeforeSuite or on first use.
     * Creates directory structure:
     * test-evidence/
     *   ├── reports/        (HTML reports)
     *   ├── logs/          (Detailed logs)
     *   └── data/          (JSON requests/responses)
     */
    public static void initializeReporting() {
        try {
            Files.createDirectories(Paths.get(REPORTS_DIR));
            Files.createDirectories(Paths.get(LOGS_DIR));
            Files.createDirectories(Paths.get(DATA_DIR));
            logger.info("Test evidence directories created: {}", EVIDENCE_DIR);
        } catch (IOException e) {
            logger.warn("Could not create evidence directories", e);
        }
    }
    
    /**
     * Start logging for a test.
     * 
     * Call this at beginning of @Test method.
     * Creates context for tracking test execution details.
     * 
     * @param testName Name of the test
     */
    public static void startTestLogging(String testName) {
        TestExecutionContext context = testContext.get();
        context.startTest(testName);
        
        logger.info("");
        logger.info("╔════════════════════════════════════════════════════════╗");
        logger.info("║ TEST START: {}", padRight(testName, 44) + " ║");
        logger.info("║ Environment: {}", padRight(Config.getEnvironment(), 43) + " ║");
        logger.info("║ Timestamp: {}", padRight(context.getStartTime(), 42) + " ║");
        logger.info("╚════════════════════════════════════════════════════════╝");
        logger.info("");
    }
    
    /**
     * End logging for a test.
     * 
     * Call this at end of @Test method (in finally block).
     * Records test execution time and generates report section.
     * 
     * @param testName Name of the test
     * @param status Test status (PASSED, FAILED, SKIPPED)
     */
    public static void endTestLogging(String testName, String status) {
        TestExecutionContext context = testContext.get();
        context.endTest(status);
        
        logger.info("");
        logger.info("╔════════════════════════════════════════════════════════╗");
        logger.info("║ TEST END: {}", padRight(testName, 44) + " ║");
        logger.info("║ Status: {}", padRight(status, 49) + " ║");
        logger.info("║ Duration: {} ms", padRight(String.valueOf(context.getDuration()), 40) + " ║");
        logger.info("║ Requests Made: {}", padRight(String.valueOf(context.getRequestCount()), 35) + " ║");
        logger.info("╚════════════════════════════════════════════════════════╝");
        logger.info("");
    }
    
    /**
     * Log detailed request information.
     * 
     * Call this before sending request to log what's being sent.
     * 
     * @param method HTTP method (GET, POST, PUT, DELETE, PATCH)
     * @param endpoint API endpoint
     * @param headers Request headers
     * @param body Request body (JSON)
     */
    public static void logRequest(String method, String endpoint, 
                                   Map<String, String> headers, String body) {
        TestExecutionContext context = testContext.get();
        context.incrementRequestCount();
        
        logger.info("");
        logger.info("─────────────────── REQUEST ───────────────────");
        logger.info("Method: {}", method);
        logger.info("Endpoint: {}", endpoint);
        
        if (headers != null && !headers.isEmpty()) {
            logger.info("Headers:");
            headers.forEach((key, value) -> 
                logger.info("  {}: {}", key, maskSensitiveValue(key, value))
            );
        }
        
        if (body != null && !body.isEmpty() && Config.isRequestLoggingEnabled()) {
            logger.info("Body: {}", formatJSON(body));
            
            // Save request to file for detailed review
            saveRequestData(method, endpoint, body);
        }
    }
    
    /**
     * Log detailed response information.
     * 
     * Call this after receiving response to log what was received.
     * 
     * @param response The Response object from REST Assured
     * @param durationMs Time taken for request (milliseconds)
     */
    public static void logResponse(Response response, long durationMs) {
        logger.info("");
        logger.info("─────────────────── RESPONSE ───────────────────");
        logger.info("Status Code: {}", response.getStatusCode());
        logger.info("Content-Type: {}", response.getContentType());
        logger.info("Response Time: {} ms", durationMs);
        
        if (Config.isResponseLoggingEnabled()) {
            try {
                String body = response.getBody().asString();
                if (body != null && !body.isEmpty()) {
                    logger.info("Body: {}", formatJSON(body));
                    
                    // Save response to file for detailed review
                    saveResponseData(response.getStatusCode(), response.getContentType(), body);
                }
            } catch (Exception e) {
                logger.warn("Could not log response body", e);
            }
        }
        
        logger.info("");
    }
    
    /**
     * Log a test action or step.
     * 
     * @param action Description of action taken
     */
    public static void logAction(String action) {
        logger.info("→ {}", action);
    }
    
    /**
     * Log a validation check.
     * 
     * @param validation Description of validation
     * @param result true if passed, false if failed
     */
    public static void logValidation(String validation, boolean result) {
        if (result) {
            logger.info("✓ {}", validation);
        } else {
            logger.error("✗ {}", validation);
        }
    }
    
    /**
     * Log an error with context.
     * 
     * @param error Error description
     * @param exception Exception that occurred
     */
    public static void logError(String error, Exception exception) {
        logger.error("ERROR: {}", error, exception);
    }
    
    /**
     * Create a test section header for grouping related logs.
     * 
     * @param section Section name
     */
    public static void logSection(String section) {
        logger.info("");
        logger.info("═════════════════════════════════════════════════════════");
        logger.info("  {}", section);
        logger.info("═════════════════════════════════════════════════════════");
    }
    
    /**
     * ==================== EVIDENCE COLLECTION ====================
     */
    
    /**
     * Save request data to file for detailed analysis.
     * 
     * Useful for:
     * - Debugging complex requests
     * - Auditing API calls
     * - Correlating with server logs
     * 
     * @param method HTTP method
     * @param endpoint API endpoint
     * @param body Request body
     */
    private static void saveRequestData(String method, String endpoint, String body) {
        try {
            String filename = String.format("request_%s_%s.json", 
                method, TIMESTAMP_FORMAT.format(new Date()));
            Path filepath = Paths.get(DATA_DIR, filename);
            
            String content = String.format(
                "{\n  \"method\": \"%s\",\n  \"endpoint\": \"%s\",\n  \"body\": %s\n}",
                method, endpoint, body
            );
            
            Files.write(filepath, content.getBytes());
            logger.debug("Request saved to: {}", filepath);
        } catch (IOException e) {
            logger.warn("Could not save request data", e);
        }
    }
    
    /**
     * Save response data to file for detailed analysis.
     * 
     * @param statusCode HTTP status code
     * @param contentType Content type of response
     * @param body Response body
     */
    private static void saveResponseData(int statusCode, String contentType, String body) {
        try {
            String filename = String.format("response_%d_%s.json", 
                statusCode, TIMESTAMP_FORMAT.format(new Date()));
            Path filepath = Paths.get(DATA_DIR, filename);
            
            String content = String.format(
                "{\n  \"statusCode\": %d,\n  \"contentType\": \"%s\",\n  \"body\": %s\n}",
                statusCode, contentType, body
            );
            
            Files.write(filepath, content.getBytes());
            logger.debug("Response saved to: {}", filepath);
        } catch (IOException e) {
            logger.warn("Could not save response data", e);
        }
    }
    
    /**
     * Generate HTML report for test execution.
     * 
     * Creates simple HTML report summarizing test results.
     * Can be enhanced with more metrics and styling.
     * 
     * @param testName Test name
     * @param status Test status
     * @param duration Duration in milliseconds
     * @param assertions Number of assertions
     */
    public static void generateHTMLReport(String testName, String status, 
                                          long duration, int assertions) {
        try {
            LocalDateTime now = LocalDateTime.now();
            String timestamp = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            
            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html>\n");
            html.append("<html>\n");
            html.append("<head>\n");
            html.append("  <title>Test Report: ").append(testName).append("</title>\n");
            html.append("  <style>\n");
            html.append("    body { font-family: Arial, sans-serif; margin: 20px; }\n");
            html.append("    .header { background: #f0f0f0; padding: 10px; border-radius: 5px; }\n");
            html.append("    .passed { color: green; }\n");
            html.append("    .failed { color: red; }\n");
            html.append("    .skipped { color: orange; }\n");
            html.append("    .metric { display: inline-block; margin: 10px 20px 10px 0; }\n");
            html.append("  </style>\n");
            html.append("</head>\n");
            html.append("<body>\n");
            html.append("  <div class='header'>\n");
            html.append("    <h1>Test Execution Report</h1>\n");
            html.append("    <p><strong>Test:</strong> ").append(testName).append("</p>\n");
            html.append("    <p><strong>Status:</strong> <span class='").append(status.toLowerCase()).append("'>").append(status).append("</span></p>\n");
            html.append("    <p><strong>Environment:</strong> ").append(Config.getEnvironment()).append("</p>\n");
            html.append("    <p><strong>Timestamp:</strong> ").append(timestamp).append("</p>\n");
            html.append("  </div>\n");
            html.append("  <div style='margin-top: 20px;'>\n");
            html.append("    <h2>Metrics</h2>\n");
            html.append("    <div class='metric'><strong>Duration:</strong> ").append(duration).append(" ms</div>\n");
            html.append("    <div class='metric'><strong>Assertions:</strong> ").append(assertions).append("</div>\n");
            html.append("  </div>\n");
            html.append("</body>\n");
            html.append("</html>\n");
            
            String filename = String.format("report_%s_%s.html", 
                testName, TIMESTAMP_FORMAT.format(new Date()));
            Path filepath = Paths.get(REPORTS_DIR, filename);
            
            Files.write(filepath, html.toString().getBytes());
            logger.info("HTML report generated: {}", filepath);
        } catch (IOException e) {
            logger.warn("Could not generate HTML report", e);
        }
    }
    
    /**
     * ==================== UTILITY METHODS ====================
     */
    
    /**
     * Format JSON string for readable logging.
     * 
     * @param json JSON string (compact)
     * @return Formatted JSON (pretty-printed)
     */
    private static String formatJSON(String json) {
        if (json == null || json.isEmpty()) {
            return "{}";
        }
        
        try {
            // Simple JSON formatting - indent by 2 spaces
            int indent = 0;
            StringBuilder formatted = new StringBuilder();
            boolean inString = false;
            
            for (char c : json.toCharArray()) {
                if (c == '"' && (formatted.length() == 0 || formatted.charAt(formatted.length() - 1) != '\\')) {
                    inString = !inString;
                }
                
                if (!inString) {
                    switch (c) {
                        case '{':
                        case '[':
                            formatted.append(c).append("\n").append("  ".repeat(++indent));
                            break;
                        case '}':
                        case ']':
                            formatted.append("\n").append("  ".repeat(--indent)).append(c);
                            break;
                        case ',':
                            formatted.append(c).append("\n").append("  ".repeat(indent));
                            break;
                        case ':':
                            formatted.append(c).append(" ");
                            break;
                        default:
                            if (c != ' ' && c != '\n' && c != '\t') {
                                formatted.append(c);
                            }
                    }
                } else {
                    formatted.append(c);
                }
            }
            
            return formatted.toString();
        } catch (Exception e) {
            return json;  // Return unformatted if error
        }
    }
    
    /**
     * Mask sensitive values in logs.
     * 
     * @param key Header or property name
     * @param value Value
     * @return Masked value if sensitive, otherwise original
     */
    private static String maskSensitiveValue(String key, String value) {
        if (key.toLowerCase().contains("authorization") ||
            key.toLowerCase().contains("token") ||
            key.toLowerCase().contains("key") ||
            key.toLowerCase().contains("password")) {
            return value.substring(0, Math.min(3, value.length())) + "***";
        }
        return value;
    }
    
    /**
     * Pad string to right with spaces.
     * 
     * Used for formatting log borders.
     * 
     * @param str String to pad
     * @param length Target length
     * @return Padded string
     */
    private static String padRight(String str, int length) {
        return String.format("%-" + length + "s", str != null ? str : "");
    }
    
    /**
     * Get current test context.
     * 
     * @return Current TestExecutionContext
     */
    public static TestExecutionContext getCurrentContext() {
        return testContext.get();
    }
    
    /**
     * Clear test context (for cleanup).
     */
    public static void clearContext() {
        testContext.remove();
    }
    
    /**
     * ==================== INNER CLASS: TEST EXECUTION CONTEXT ====================
     */
    
    /**
     * Tracks execution details for current test.
     */
    public static class TestExecutionContext {
        private String testName;
        private String status;
        private long startTime;
        private long endTime;
        private int requestCount;
        private int assertionCount;
        
        public void startTest(String name) {
            this.testName = name;
            this.startTime = System.currentTimeMillis();
            this.requestCount = 0;
            this.assertionCount = 0;
        }
        
        public void endTest(String testStatus) {
            this.status = testStatus;
            this.endTime = System.currentTimeMillis();
        }
        
        public void incrementRequestCount() {
            this.requestCount++;
        }
        
        public void incrementAssertionCount() {
            this.assertionCount++;
        }
        
        public String getTestName() { return testName; }
        public String getStatus() { return status; }
        public long getDuration() { return endTime - startTime; }
        public int getRequestCount() { return requestCount; }
        public int getAssertionCount() { return assertionCount; }
        public String getStartTime() { 
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(startTime));
        }
    }
}
