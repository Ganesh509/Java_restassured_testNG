package com.api.framework;

import com.api.framework.api.APIClient;
import com.api.framework.services.UserService;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeSuite;

/**
 * BaseTest is the foundation class for all API tests.
 * 
 * Responsibilities:
 * 1. Initialize REST Assured configurations
 * 2. Set up common request specifications (headers, content-type, etc.)
 * 3. Set up response specifications (content-type, status codes)
 * 4. Provide logging for visibility
 * 5. Handle base URL setup
 * 6. Provide utility methods for all tests
 * 
 * Why This Is Needed:
 * - DRY Principle: Avoid repeating setup code in every test
 * - Centralized Configuration: Change settings in one place
 * - Maintainability: Easy to add new common functionality
 * - Reusability: All tests inherit from this
 * 
 * Design Pattern: Template Method Pattern
 * - BeforeSuite: Runs once before all tests
 * - BeforeClass: Runs before each test class
 */
public class BaseTest {
    
    // Logger instance for this class
    protected Logger logger = LoggerFactory.getLogger(this.getClass());
    
    // REST Assured Specifications
    protected RequestSpecification requestSpec;
    protected ResponseSpecification responseSpec;
    
    // Response Handler for centralized API calls
    protected ResponseHandler responseHandler;
    protected APIClient apiClient;
    protected UserService userService;
    
    /**
     * This method runs ONCE before the entire test suite starts.
     * 
     * Use Case: Initialize global REST Assured settings that apply to all tests
     * 
     * Interview Question: "When does @BeforeSuite run?"
     * Answer: Once, before any @BeforeClass, @Test, or @AfterClass methods
     */
    @BeforeSuite
    public void setUpSuite() {
        logger.info("========== TEST SUITE STARTING ==========");
        logger.info("Loading configuration from Config class...");
        logger.info("Environment: {}", Config.getEnvironment());
        
        // Get configuration from Config class (Step 7)
        String baseURL = Config.getBaseURL();
        int connectionTimeout = Config.getConnectionTimeout();
        int socketTimeout = Config.getTimeout();
        
        logger.info("Configuration loaded:");
        logger.info("  Base URL: {}", baseURL);
        logger.info("  Connection Timeout: {} ms", connectionTimeout);
        logger.info("  Socket Timeout: {} ms", socketTimeout);
        
        // Global configuration for all REST Assured calls
        RestAssured.baseURI = baseURL;
        
        // Set the base path (useful if API has a common prefix like /api/v1)
        RestAssured.basePath = "";
        
        // Set timeouts from configuration
        RestAssured.config = RestAssured.config()
                .httpClient(io.restassured.config.HttpClientConfig.httpClientConfig()
                        .setParam("http.connection.timeout", connectionTimeout)
                        .setParam("http.socket.timeout", socketTimeout));
        
        logger.info("REST Assured configured with environment-specific settings");
    }
    
    /**
     * This method runs BEFORE each test class.
     * 
     * Use Case: Set up common request/response specifications for tests
     * 
     * Interview Question: "What's the difference between @BeforeSuite and @BeforeClass?"
     * Answer: 
     * - @BeforeSuite: Once for entire test suite
     * - @BeforeClass: Before each test class (multiple times)
     * 
     * What are RequestSpec and ResponseSpec?
     * - RequestSpec: Defines how requests should be built (headers, content-type, etc.)
     * - ResponseSpec: Defines what we expect from responses (status, content-type, etc.)
     */
    @BeforeClass
    public void setUpClass() {
        logger.info("========== Setting up test class: {} ==========", 
                   this.getClass().getSimpleName());
        
        // Build the RequestSpecification
        this.requestSpec = buildRequestSpecification();
        
        // Build the ResponseSpecification
        this.responseSpec = buildResponseSpecification();
        
        // Initialize ResponseHandler with prepared RequestSpec
        this.responseHandler = new ResponseHandler(requestSpec);
        this.apiClient = new APIClient(requestSpec);
        this.userService = new UserService(apiClient);

        logger.debug("Request and Response specifications prepared");
    }
    
    /**
     * Builds the RequestSpecification with common headers and settings.
     * 
     * What Does It Do?
     * - Sets up common headers that ALL requests will have
     * - Sets content-type to JSON (most REST APIs)
     * - Can be overridden in subclasses for specific needs
     * 
     * Interview Question: "Why use RequestSpecification instead of setting headers in each test?"
     * Answer: 
     * - Reduces code duplication
     * - Makes code maintainable (change headers in one place)
     * - Ensures consistency across all tests
     * - Real-world example: If API changes to require new auth header, change here
     * 
     * @return RequestSpecification object
     */
    protected RequestSpecification buildRequestSpecification() {
        logger.debug("Building RequestSpecification with common headers");
        
        RequestSpecBuilder builder = new RequestSpecBuilder()
                .setBaseUri(Config.getBaseURL())
                .setContentType(ContentType.JSON)
                .addHeader("Accept", "application/json")
                .addHeader("User-Agent", "RestAssured-Framework/1.0");
        
        // Add API key if configured (from Step 7 Config)
        String apiKey = Config.getAPIKey();
        if (apiKey != null && !apiKey.isEmpty()) {
            builder.addHeader("Authorization", "Bearer " + apiKey);
            logger.debug("API Key added to RequestSpecification from Config");
        }
        
        return builder.build();
    }
    
    /**
     * Builds the ResponseSpecification with common assertions.
     * 
     * What Does It Do?
     * - Sets up common response validations
     * - Ensures response content-type is JSON
     * - Can validate status codes that apply to all requests
     * 
     * Interview Question: "What can ResponseSpecification validate?"
     * Answer:
     * - Content-Type
     * - Status codes (200, 404, 500, etc.)
     * - Response time
     * - Headers
     * - Custom matchers
     * 
     * Why Build This in BaseTest?
     * - Some validations are common to ALL API responses
     * - Reduces repetition in test methods
     * - Example: All successful responses should be JSON
     * 
     * @return ResponseSpecification object
     */
    protected ResponseSpecification buildResponseSpecification() {
        logger.debug("Building ResponseSpecification with common validations");
        
        return new ResponseSpecBuilder()
                .expectContentType(ContentType.JSON)
                // We DON'T validate status code here because it varies by endpoint
                // Some return 200, others 201, 404, etc.
                // Status validation happens in individual tests
                .build();
    }
    
    /**
     * Utility method to log test start.
     * 
     * Use in every test like:
     * @Test
     * public void testGetUser() {
     *     logTestStart("Get User Test");
     *     // test code
     * }
     * 
     * Why?
     * - Makes logs easier to read
     * - Shows test boundaries clearly
     * - Useful for debugging in CI/CD logs
     * 
     * @param testName Name of the test
     */
    protected void logTestStart(String testName) {
        logger.info("");
        logger.info("========== TEST START: {} ==========", testName);
        logger.info("Timestamp: {}", System.currentTimeMillis());
    }
    
    /**
     * Utility method to log test end.
     * 
     * Use in every test like:
     * @Test
     * public void testGetUser() {
     *     logTestStart("Get User Test");
     *     // test code
     *     logTestEnd("Get User Test");
     * }
     * 
     * @param testName Name of the test
     */
    protected void logTestEnd(String testName) {
        logger.info("========== TEST END: {} ==========", testName);
        logger.info("");
    }
    
    /**
     * Utility method to get the RequestSpecification.
     * Used in tests to make HTTP requests.
     * 
     * Example:
     * getRequestSpec()
     *     .when()
     *     .get("/users/1")
     *     .then()
     *     .statusCode(200);
     * 
     * @return RequestSpecification object
     */
    protected RequestSpecification getRequestSpec() {
        return requestSpec;
    }
    
    /**
     * Utility method to get the ResponseHandler.
     * Used to make HTTP requests with centralized logging.
     * 
     * Example:
     * Response response = getResponseHandler().get("/users/1");
     * 
     * @return ResponseHandler object
     */
    protected ResponseHandler getResponseHandler() {
        return responseHandler;
    }
    
    /**
     * Utility method to get fresh RequestSpecification for each request.
     * 
     * Why fresh? 
     * - Sometimes you need to add custom headers for specific tests
     * - This ensures modifications don't affect other tests
     * 
     * Example:
     * RequestSpecification spec = getNewRequestSpec();
     * spec.header("Authorization", "Bearer token123");
     * 
     * @return new RequestSpecification object
     */
    protected RequestSpecification getNewRequestSpec() {
        logger.debug("Creating new RequestSpecification");
        return buildRequestSpecification();
    }
    
    /**
     * Utility method to log important request/response details.
     * 
     * Interview Question: "How do you debug API tests that fail?"
     * Answer: 
     * - Log the request: URL, method, headers, body
     * - Log the response: status code, headers, body
     * - Use RestAssured's logging capabilities
     * - We'll do this in Step 3 with a response handler
     * 
     * @param message The message to log
     */
    protected void logDebugInfo(String message) {
        logger.debug("DEBUG: {}", message);
    }
    
    protected APIClient getApiClient() {
        return apiClient;
    }
    
    protected UserService getUserService() {
        return userService;
    }
}
