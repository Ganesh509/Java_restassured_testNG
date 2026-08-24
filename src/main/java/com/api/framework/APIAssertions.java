package com.api.framework;

import io.restassured.response.Response;
import org.hamcrest.Matcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.testng.Assert.*;

/**
 * APIAssertions class provides reusable assertion methods for API testing.
 * 
 * Purpose:
 * --------
 * Instead of writing long assertion chains, use these helper methods.
 * Benefits:
 * 1. Cleaner test code (readability)
 * 2. Consistent assertion style across all tests
 * 3. Better error messages when assertions fail
 * 4. Reusable across all test classes
 * 5. Easy to extend with new assertion types
 * 
 * Design Pattern: Builder/Utility Pattern
 * - Static methods for easy access (no need to instantiate)
 * - All methods public static for direct use: APIAssertions.assertStatusCode(...)
 * 
 * Why This Is Needed:
 * ------------------
 * Without Custom Assertions (Verbose):
 * response.then()
 *     .statusCode(200)
 *     .body("id", notNullValue())
 *     .body("email", containsString("@"))
 *     .body("users", hasSize(greaterThan(0)));
 * 
 * With Custom Assertions (Clean):
 * APIAssertions.assertStatusCode(response, 200);
 * APIAssertions.assertFieldExists(response, "id", "email");
 * APIAssertions.assertFieldContains(response, "email", "@");
 * APIAssertions.assertListNotEmpty(response, "users");
 * 
 * Real-world Exception:
 * - Production frameworks use custom assertions
 * - Managers can read tests without technical knowledge
 * - Non-technical stakeholders understand test logic
 * 
 * Interview Question: "Why create custom assertions instead of using REST Assured matchers?"
 * Answer: "Custom assertions improve code readability and maintainability. They make tests 
 * readable by non-technical people. They're reusable across all tests. They provide consistent 
 * error messages."
 */
public class APIAssertions {
    
    private static final Logger logger = LoggerFactory.getLogger(APIAssertions.class);
    
    /**
     * Assert that response status code matches expected value.
     * 
     * Most basic and important assertion.
     * 
     * Use Case:
     * APIAssertions.assertStatusCode(response, 200);
     * 
     * Real World:
     * - GET /users/1 should return 200 OK
     * - POST /users should return 201 Created
     * - GET /nonexistent should return 404 Not Found
     * - Invalid request should return 400 Bad Request
     * 
     * Interview Question: "What status codes matter in API testing?"
     * Answer: 200 (OK), 201 (Created), 204 (No Content), 400 (Bad Request), 
     * 401 (Unauthorized), 403 (Forbidden), 404 (Not Found), 500 (Server Error)
     * 
     * @param response The API response
     * @param expectedStatusCode The expected HTTP status code
     * @throws AssertionError if status code doesn't match
     */
    public static void assertStatusCode(Response response, int expectedStatusCode) {
        int actualStatusCode = response.getStatusCode();
        
        if (actualStatusCode != expectedStatusCode) {
            String errorMsg = String.format(
                "Status code mismatch! Expected: %d, Actual: %d, Response: %s",
                expectedStatusCode, actualStatusCode, response.getBody().asString()
            );
            logger.error(errorMsg);
            fail(errorMsg);
        }
        
        logger.info("✓ Status code assertion passed: {}", expectedStatusCode);
    }
    
    /**
     * Assert that a JSON field exists in response.
     * 
     * Use Case:
     * APIAssertions.assertFieldExists(response, "id");
     * APIAssertions.assertFieldExists(response, "id", "name", "email");
     * 
     * Real World:
     * - Verify response has required fields
     * - Check nested objects exist (user.address)
     * - Check array exists (items, posts, comments)
     * 
     * Interview Question: "How do you verify response structure?"
     * Answer: "Use JsonPath to check field existence. Example: 
     * assertFieldExists(response, 'id', 'name', 'email')"
     * 
     * @param response The API response
     * @param fieldPaths JSON paths to verify exist (example: "name", "user.email")
     * @throws AssertionError if any field doesn't exist
     */
    public static void assertFieldExists(Response response, String... fieldPaths) {
        for (String fieldPath : fieldPaths) {
            try {
                Object field = response.jsonPath().get(fieldPath);
                
                if (field == null) {
                    String errorMsg = String.format("Field '%s' is null or doesn't exist", fieldPath);
                    logger.error(errorMsg);
                    fail(errorMsg);
                }
                
                logger.debug("✓ Field exists: {} = {}", fieldPath, field);
                
            } catch (Exception e) {
                String errorMsg = String.format("Field '%s' not found: %s", fieldPath, e.getMessage());
                logger.error(errorMsg);
                fail(errorMsg);
            }
        }
        
        logger.info("✓ All fields exist: {}", String.join(", ", fieldPaths));
    }
    
    /**
     * Assert that a JSON field has expected value.
     * 
     * Use Case:
     * APIAssertions.assertFieldEquals(response, "id", 1);
     * APIAssertions.assertFieldEquals(response, "name", "John");
     * APIAssertions.assertFieldEquals(response, "status", "active");
     * 
     * Real World:
     * - Verify user ID in response
     * - Verify created item has correct name
     * - Verify order status is "shipped"
     * 
     * @param response The API response
     * @param fieldPath JSON path to field
     * @param expectedValue Expected value
     * @throws AssertionError if field value doesn't match
     */
    public static void assertFieldEquals(Response response, String fieldPath, Object expectedValue) {
        Object actualValue = response.jsonPath().get(fieldPath);
        
        if (!actualValue.equals(expectedValue)) {
            String errorMsg = String.format(
                "Field '%s' mismatch! Expected: %s, Actual: %s",
                fieldPath, expectedValue, actualValue
            );
            logger.error(errorMsg);
            fail(errorMsg);
        }
        
        logger.info("✓ Field assertion passed: {} = {}", fieldPath, expectedValue);
    }
    
    /**
     * Assert that a JSON field contains a substring.
     * 
     * Use Case:
     * APIAssertions.assertFieldContains(response, "email", "@");
     * APIAssertions.assertFieldContains(response, "url", "https://");
     * APIAssertions.assertFieldContains(response, "message", "success");
     * 
     * Real World:
     * - Verify email format (contains @)
     * - Verify URL starts with https
     * - Verify success message
     * 
     * Interview Question: "How do you validate string patterns?"
     * Answer: "Use assertFieldContains for substring matching, or 
     * use regex for complex patterns."
     * 
     * @param response The API response
     * @param fieldPath JSON path to field
     * @param substring String that should be in the field value
     * @throws AssertionError if substring not found
     */
    public static void assertFieldContains(Response response, String fieldPath, String substring) {
        String fieldValue = response.jsonPath().getString(fieldPath);
        
        if (fieldValue == null || !fieldValue.contains(substring)) {
            String errorMsg = String.format(
                "Field '%s' doesn't contain '%s'. Actual value: %s",
                fieldPath, substring, fieldValue
            );
            logger.error(errorMsg);
            fail(errorMsg);
        }
        
        logger.info("✓ Field contains assertion passed: {} contains '{}'", fieldPath, substring);
    }
    
    /**
     * Assert that a JSON field is NOT null.
     * 
     * Use Case:
     * APIAssertions.assertFieldNotNull(response, "id");
     * APIAssertions.assertFieldNotNull(response, "createdAt");
     * 
     * Real World:
     * - Verify ID was generated
     * - Verify timestamp was set
     * - Verify required fields have values
     * 
     * @param response The API response
     * @param fieldPath JSON path to field
     * @throws AssertionError if field is null
     */
    public static void assertFieldNotNull(Response response, String fieldPath) {
        Object fieldValue = response.jsonPath().get(fieldPath);
        
        if (fieldValue == null) {
            String errorMsg = String.format("Field '%s' is null but shouldn't be", fieldPath);
            logger.error(errorMsg);
            fail(errorMsg);
        }
        
        logger.info("✓ Field not null assertion passed: {}", fieldPath);
    }
    
    /**
     * Assert that a JSON field is null.
     * 
     * Use Case:
     * APIAssertions.assertFieldNull(response, "deletedAt");
     * APIAssertions.assertFieldNull(response, "error");
     * 
     * Real World:
     * - Verify no error message (error field is null)
     * - Verify soft delete not completed
     * 
     * @param response The API response
     * @param fieldPath JSON path to field
     * @throws AssertionError if field is NOT null
     */
    public static void assertFieldNull(Response response, String fieldPath) {
        Object fieldValue = response.jsonPath().get(fieldPath);
        
        if (fieldValue != null) {
            String errorMsg = String.format(
                "Field '%s' should be null but is: %s",
                fieldPath, fieldValue
            );
            logger.error(errorMsg);
            fail(errorMsg);
        }
        
        logger.info("✓ Field is null assertion passed: {}", fieldPath);
    }
    
    /**
     * Assert that a JSON array/list has specific size.
     * 
     * Use Case:
     * APIAssertions.assertListSize(response, "items", 5);
     * APIAssertions.assertListSize(response, "users", 10);
     * 
     * Real World:
     * - Verify pagination returns correct count
     * - Verify filter returned expected records
     * - Verify empty list
     * 
     * @param response The API response
     * @param fieldPath JSON path to array field
     * @param expectedSize Expected array size
     * @throws AssertionError if size doesn't match
     */
    public static void assertListSize(Response response, String fieldPath, int expectedSize) {
        List<?> list = response.jsonPath().getList(fieldPath);
        int actualSize = list != null ? list.size() : 0;
        
        if (actualSize != expectedSize) {
            String errorMsg = String.format(
                "Array '%s' size mismatch! Expected: %d, Actual: %d",
                fieldPath, expectedSize, actualSize
            );
            logger.error(errorMsg);
            fail(errorMsg);
        }
        
        logger.info("✓ List size assertion passed: {} has {} items", fieldPath, expectedSize);
    }
    
    /**
     * Assert that a JSON array/list is NOT empty.
     * 
     * Use Case:
     * APIAssertions.assertListNotEmpty(response, "items");
     * APIAssertions.assertListNotEmpty(response, "users");
     * APIAssertions.assertListNotEmpty(response, "$");  // Entire response is array
     * 
     * Real World:
     * - Verify search returned results
     * - Verify pagination has items
     * - Verify list endpoint not empty
     * 
     * Interview Question: "How do you verify array is not empty?"
     * Answer: "Use assertListNotEmpty(response, 'items'). The second parameter 
     * is JsonPath to the array."
     * 
     * @param response The API response
     * @param fieldPath JSON path to array field
     * @throws AssertionError if array is null or empty
     */
    public static void assertListNotEmpty(Response response, String fieldPath) {
        List<?> list = response.jsonPath().getList(fieldPath);
        
        if (list == null || list.isEmpty()) {
            String errorMsg = String.format(
                "Array '%s' is empty or null but shouldn't be",
                fieldPath
            );
            logger.error(errorMsg);
            fail(errorMsg);
        }
        
        logger.info("✓ List not empty assertion passed: {} has {} items", fieldPath, list.size());
    }
    
    /**
     * Assert that a JSON array/list is empty.
     * 
     * Use Case:
     * APIAssertions.assertListEmpty(response, "items");
     * APIAssertions.assertListEmpty(response, "errors");
     * 
     * Real World:
     * - Verify no errors after operation
     * - Verify no items returned by filter
     * 
     * @param response The API response
     * @param fieldPath JSON path to array field
     * @throws AssertionError if array is not empty
     */
    public static void assertListEmpty(Response response, String fieldPath) {
        List<?> list = response.jsonPath().getList(fieldPath);
        
        if (list != null && !list.isEmpty()) {
            String errorMsg = String.format(
                "Array '%s' should be empty but has %d items",
                fieldPath, list.size()
            );
            logger.error(errorMsg);
            fail(errorMsg);
        }
        
        logger.info("✓ List is empty assertion passed: {}", fieldPath);
    }
    
    /**
     * Assert that a JSON array contains a specific value.
     * 
     * Use Case:
     * APIAssertions.assertListContains(response, "ids", 1);
     * APIAssertions.assertListContains(response, "names", "John");
     * APIAssertions.assertListContains(response, "statuses", "active");
     * 
     * Real World:
     * - Verify ID in response list
     * - Verify user name in results
     * - Verify status exists in array
     * 
     * @param response The API response
     * @param fieldPath JSON path to array field
     * @param value Value that should be in array
     * @throws AssertionError if value not found
     */
    public static void assertListContains(Response response, String fieldPath, Object value) {
        List<?> list = response.jsonPath().getList(fieldPath);
        
        if (list == null || !list.contains(value)) {
            String errorMsg = String.format(
                "Array '%s' doesn't contain value: %s",
                fieldPath, value
            );
            logger.error(errorMsg);
            fail(errorMsg);
        }
        
        logger.info("✓ List contains assertion passed: {} contains '{}'", fieldPath, value);
    }
    
    /**
     * Assert that a JSON field is of expected type.
     * 
     * Use Case:
     * APIAssertions.assertFieldType(response, "id", Integer.class);
     * APIAssertions.assertFieldType(response, "name", String.class);
     * APIAssertions.assertFieldType(response, "items", List.class);
     * APIAssertions.assertFieldType(response, "user", Map.class);
     * 
     * Real World:
     * - Verify ID is number (not string)
     * - Verify name is text
     * - Verify items is array
     * - Verify data structure is correct
     * 
     * Interview Question: "How do you validate response data types?"
     * Answer: "Use assertFieldType to verify field is expected type 
     * (Integer, String, List, Map, etc.)"
     * 
     * @param response The API response
     * @param fieldPath JSON path to field
     * @param expectedType Expected class type
     * @throws AssertionError if type doesn't match
     */
    public static void assertFieldType(Response response, String fieldPath, Class<?> expectedType) {
        Object fieldValue = response.jsonPath().get(fieldPath);
        
        if (fieldValue == null) {
            logger.warn("Field '{}' is null, cannot check type", fieldPath);
            return;
        }
        
        if (!expectedType.isInstance(fieldValue)) {
            String errorMsg = String.format(
                "Field '%s' type mismatch! Expected: %s, Actual: %s",
                fieldPath, expectedType.getSimpleName(), fieldValue.getClass().getSimpleName()
            );
            logger.error(errorMsg);
            fail(errorMsg);
        }
        
        logger.info("✓ Field type assertion passed: {} is {}", fieldPath, expectedType.getSimpleName());
    }
    
    /**
     * Assert response status code is one of acceptable values.
     * 
     * Use Case:
     * APIAssertions.assertStatusCodeIn(response, 200, 201, 204);
     * APIAssertions.assertStatusCodeIn(response, 400, 401, 403);
     * 
     * Real World:
     * - POST might return 200 or 201 depending on API
     * - DELETE might return 200 or 204
     * 
     * @param response The API response
     * @param acceptableStatusCodes Any of these status codes acceptable
     * @throws AssertionError if status not in acceptable list
     */
    public static void assertStatusCodeIn(Response response, int... acceptableStatusCodes) {
        int actualStatusCode = response.getStatusCode();
        boolean found = false;
        
        for (int code : acceptableStatusCodes) {
            if (actualStatusCode == code) {
                found = true;
                break;
            }
        }
        
        if (!found) {
            String errorMsg = String.format(
                "Status code %d is not acceptable! Acceptable: %s",
                actualStatusCode, java.util.Arrays.toString(acceptableStatusCodes)
            );
            logger.error(errorMsg);
            fail(errorMsg);
        }
        
        logger.info("✓ Status code assertion passed: {} is acceptable", actualStatusCode);
    }
    
    /**
     * Assert that response status is NOT one of specific values.
     * 
     * Use Case:
     * APIAssertions.assertStatusCodeNotIn(response, 500, 503);
     * APIAssertions.assertStatusCodeNotIn(response, 401, 403);
     * 
     * Real World:
     * - Verify not server error
     * - Verify not unauthorized
     * 
     * @param response The API response
     * @param unacceptableStatusCodes Any of these codes fail assertion
     * @throws AssertionError if status is in unacceptable list
     */
    public static void assertStatusCodeNotIn(Response response, int... unacceptableStatusCodes) {
        int actualStatusCode = response.getStatusCode();
        
        for (int code : unacceptableStatusCodes) {
            if (actualStatusCode == code) {
                String errorMsg = String.format(
                    "Status code %d is not acceptable! Unacceptable: %s",
                    actualStatusCode, java.util.Arrays.toString(unacceptableStatusCodes)
                );
                logger.error(errorMsg);
                fail(errorMsg);
            }
        }
        
        logger.info("✓ Status code assertion passed: {} is not in unacceptable list", actualStatusCode);
    }
    
    /**
     * Assert that response content type matches expected.
     * 
     * Use Case:
     * APIAssertions.assertContentType(response, "application/json");
     * APIAssertions.assertContentType(response, "text/plain");
     * APIAssertions.assertContentType(response, "application/xml");
     * 
     * Real World:
     * - Verify API returns JSON (not HTML error page)
     * - Verify file download returns correct type
     * 
     * Interview Question: "How do you verify response content type?"
     * Answer: "Use assertContentType(response, 'application/json'). 
     * Makes sure API returns expected format."
     * 
     * @param response The API response
     * @param expectedContentType Expected content type
     * @throws AssertionError if content type doesn't match
     */
    public static void assertContentType(Response response, String expectedContentType) {
        String actualContentType = response.getHeader("Content-Type");
        
        if (actualContentType == null || !actualContentType.contains(expectedContentType)) {
            String errorMsg = String.format(
                "Content-Type mismatch! Expected: %s, Actual: %s",
                expectedContentType, actualContentType
            );
            logger.error(errorMsg);
            fail(errorMsg);
        }
        
        logger.info("✓ Content-Type assertion passed: {}", expectedContentType);
    }
    
    /**
     * Assert that response has a specific header.
     * 
     * Use Case:
     * APIAssertions.assertHeaderExists(response, "X-Total-Count");
     * APIAssertions.assertHeaderExists(response, "Set-Cookie");
     * 
     * Real World:
     * - Verify pagination header present
     * - Verify authentication cookie set
     * 
     * @param response The API response
     * @param headerName Header name to check
     * @throws AssertionError if header doesn't exist
     */
    public static void assertHeaderExists(Response response, String headerName) {
        String headerValue = response.getHeader(headerName);
        
        if (headerValue == null) {
            String errorMsg = String.format("Header '%s' doesn't exist", headerName);
            logger.error(errorMsg);
            fail(errorMsg);
        }
        
        logger.info("✓ Header exists assertion passed: {} = {}", headerName, headerValue);
    }
    
    /**
     * Assert that response has specific header with expected value.
     * 
     * Use Case:
     * APIAssertions.assertHeaderEquals(response, "X-Total-Count", "100");
     * APIAssertions.assertHeaderEquals(response, "Content-Type", "application/json");
     * 
     * @param response The API response
     * @param headerName Header name
     * @param expectedValue Expected header value
     * @throws AssertionError if header value doesn't match
     */
    public static void assertHeaderEquals(Response response, String headerName, String expectedValue) {
        String actualValue = response.getHeader(headerName);
        
        if (actualValue == null || !actualValue.equals(expectedValue)) {
            String errorMsg = String.format(
                "Header '%s' mismatch! Expected: %s, Actual: %s",
                headerName, expectedValue, actualValue
            );
            logger.error(errorMsg);
            fail(errorMsg);
        }
        
        logger.info("✓ Header equals assertion passed: {} = {}", headerName, expectedValue);
    }
    
    /**
     * Assert that response is valid JSON.
     * 
     * Use Case:
     * APIAssertions.assertValidJSON(response);
     * 
     * Real World:
     * - Verify response is parseable JSON
     * - Verify not HTML error page
     * 
     * @param response The API response
     * @throws AssertionError if response is not valid JSON
     */
    public static void assertValidJSON(Response response) {
        try {
            response.jsonPath().get();
            logger.info("✓ Valid JSON assertion passed");
        } catch (Exception e) {
            String errorMsg = String.format(
                "Response is not valid JSON: %s",
                e.getMessage()
            );
            logger.error(errorMsg);
            fail(errorMsg);
        }
    }

    public static void assertTrue(boolean contains, String string) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'assertTrue'");
    }
}
