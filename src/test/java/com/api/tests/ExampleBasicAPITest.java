package com.api.tests;

import com.api.framework.BaseTest;
import com.api.framework.builder.UserBuilder;
import com.api.framework.model.User;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

/**
 * Example test class demonstrating how to use BaseTest.
 *
 * Notice:
 * 1. Class extends BaseTest - inherits all setup and utilities
 * 2. Tests use getRequestSpec() - inherited preparation
 * 3. Tests have access to logger - for debugging
 * 4. No setup/teardown code - inherited from BaseTest
 *
 * This is the default smoke test used by the TestNG suite.
 */
public class ExampleBasicAPITest extends BaseTest {

    /**
     * Test 1: Simple GET request with response logging.
     *
     * Test Scenario: Get a user by ID from JSONPlaceholder API
     * Expected: Status 200 and response contains user data
     *
     * REST Assured Syntax:
     * given()              → Set up request (headers, body, etc.)
     * .when()              → Perform action (GET, POST, etc.)
     * .then()              → Assert response (status, body, etc.)
     *
     * Interview Question: "Explain the Given-When-Then pattern in REST Assured"
     * Answer:
     * - Given: Setup phase - prepare request with headers, body, params
     * - When: Action phase - make HTTP request (GET, POST, PUT, DELETE)
     * - Then: Assertion phase - validate response (status, body, headers)
     * This follows BDD (Behavior-Driven Development) style
     */
    @Test
    public void testGetUserById() {
        logTestStart("Get User By ID");

        User user = getUserService().getUserById(1).as(User.class);

        logger.info("User from service model: {}", user);
        assert user.getId() == 1;
        assert user.getName() != null;
        assert user.getEmail() != null;

        logTestEnd("Get User By ID");
    }

    /**
     * Test 2: GET request with body assertions.
     *
     * Test Scenario: Get a user and validate response body contains expected fields
     *
     * Interview Question: "How do you validate JSON response fields?"
     * Answer:
     * - Use Hamcrest matchers (hasItem, notNullValue, etc.)
     * - Use JsonPath to extract values
     * - Use custom assertions (we'll do this in Step 4)
     */
    @Test
    public void testGetUserValidateBody() {
        logTestStart("Get User - Validate the Response Body unit");

        given()
                .spec(getRequestSpec())
                .when()
                .get("/users/1")
                .then()
                .statusCode(200)
                .body("id", equalTo(1))                    // Validate id is 1
                .body("name", notNullValue())              // Validate name exists
                .body("email", containsString("@"))        // Validate email format
                .body("username", notNullValue());         // Validate username exists

        logTestEnd("Get User - Validate Response Body");
    }

    /**
     * Test 3: POST request with request body.
     *
     * Test Scenario: Create a new post via POST request
     *
     * Interview Question: "How do you send JSON body in REST Assured?"
     * Answer:
     * - .body(object) for simple objects
     * - .body(jsonString) for JSON strings
     * - We'll use a builder pattern for complex objects (Step 5)
     */
    @Test
    public void testCreatePost() {
        logTestStart("Create New Post");

        String postBody = "{\n" +
                "  \"title\": \"Test Post\",\n" +
                "  \"body\": \"This is a test post\",\n" +
                "  \"userId\": 1\n" +
                "}";

        given()
                .spec(getRequestSpec())
                .body(postBody)                    // Send JSON body
                .when()
                .post("/posts")                    // POST endpoint
                .then()
                .statusCode(201)                   // Assert: 201 Created
                .body("id", notNullValue())        // Assert: Response has ID
                .body("title", equalTo("Test Post"));

        logTestEnd("Create New Post");
    }

    /**
     * Test 4: Handling different status codes.
     *
     * Test Scenario: Request a user that doesn't exist (404 Not Found)
     *
     * Interview Question: "How do you test error scenarios in API testing?"
     * Answer:
     * - Test 400 Bad Request - invalid parameters
     * - Test 401 Unauthorized - no/invalid authentication
     * - Test 403 Forbidden - authenticated but no permission
     * - Test 404 Not Found - resource doesn't exist
     * - Test 500 Server Error - server crashed
     */
    @Test
    public void testGetNonExistentUser() {
        logTestStart("Get Non-existent User - Should Return 404");

        given()
                .spec(getRequestSpec())
                .when()
                .get("/users/99999")               // User that doesn't exist
                .then()
                .statusCode(404);                  // Assert: 404 Not Found

        logTestEnd("Get Non-existent User - Should Return 404");
    }

    /**
     * Test 5: Extract and use response data.
     *
     * Test Scenario: Get list of users and verify count
     *
     * Interview Question: "How do you reuse response data in tests?"
     * Answer:
     * - Extract response using .extract()
     * - Convert to object or list
     * - Use in assertions or next API calls
     */
    @Test
    public void testGetUsersAndVerifyCount() {
        logTestStart("Get Users - Verify Array Size");

        int userCount = given()
                .spec(getRequestSpec())
                .when()
                .get("/users")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("$")                      // Get entire JSON array
                .size();

        logger.info("Total users returned: {}", userCount);

        if (userCount > 0) {
            logger.info("✓ Users list is not empty");
        }

        logTestEnd("Get Users - Verify Array Size");
    }

    @Test
    public void testCreateUserWithPojo() {
        logTestStart("Create User via POJO");

        User user = new UserBuilder()
                .withName("Service User")
                .withUsername("service.user")
                .withEmail("service.user@example.com")
                .withStatus("active")
                .build();

        Response response = getUserService().createUser(user);

        response.then()
                .statusCode(201);

        User createdUser = response.as(User.class);
        logger.info("Created user: {}", createdUser);

        logTestEnd("Create User via POJO");
    }
}
