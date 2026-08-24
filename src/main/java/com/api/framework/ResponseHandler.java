package com.api.framework;

import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static io.restassured.RestAssured.given;

/**
 * ResponseHandler class provides a centralized layer for all HTTP requests.
 * 
 * Purpose:
 * --------
 * Instead of writing given().when().then() in every test, we use ResponseHandler.
 * This provides:
 * 1. Centralized logging of requests/responses (what was sent, what we got back)
 * 2. Error handling for common issues
 * 3. Convenience methods for common HTTP operations
 * 4. Making debugging easier (all requests logged in one place)
 * 5. Reusable across all tests
 * 
 * Design Pattern: Facade Pattern
 * - Provides simplified interface to REST Assured
 * - Hides complexity of given().when().then() chain
 * 
 * Why This Is Needed:
 * ------------------
 * Raw REST Assured:
 * given().baseUri("...").header("...").body(...).when().post(...).then()...
 * 
 * With ResponseHandler:
 * handler.post(endpoint, body)
 * 
 * The handler handles:
 * - Base URI setup
 * - Headers setup
 * - Request logging
 * - Response logging
 * - Error handling
 * 
 * Real-world Exception:
 * - Production code uses this so QA team doesn't write raw REST Assured
 * - All API interactions go through this one class for consistency
 * - Easy to add new features (retry logic, metrics, etc.)
 * 
 * Interview Question: "What's the purpose of ResponseHandler?"
 * Answer: "It's a wrapper around REST Assured that centralizes HTTP requests. 
 * Provides logging, error handling, and convenience methods. Instead of complex 
 * given().when().then() chains in every test, tests use simple handler.get(endpoint)."
 */
public class ResponseHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(ResponseHandler.class);
    
    private final RequestSpecification requestSpec;
    
    /**
     * Constructor takes RequestSpecification from BaseTest.
     * 
     * Why constructor parameter?
     * - RequestSpec is prepared in BaseTest (headers, auth, etc.)
     * - ResponseHandler uses the same spec for all requests
     * - Ensures consistency across all HTTP calls
     * 
     * @param requestSpec Prepared request specification from BaseTest
     */
    public ResponseHandler(RequestSpecification requestSpec) {
        this.requestSpec = requestSpec;
    }
    
    /**
     * Performs a GET request to the specified endpoint.
     * 
     * Logs:
     * - Request: endpoint, method, headers
     * - Response: status code, response time, body preview
     * 
     * Use Case:
     * Response response = handler.get("/users/1");
     * 
     * Real World:
     * - Fetch user profile: handler.get("/api/user/" + userId)
     * - Get product list: handler.get("/api/products?page=1&size=10")
     * - Fetch order details: handler.get("/api/orders/" + orderId)
     * 
     * Interview Question: "How do you handle GET requests in your framework?"
     * Answer: "I use ResponseHandler.get(endpoint) which logs requests/responses 
     * and handles errors centrally. This is better than raw REST Assured because 
     * all requests go through one place."
     * 
     * @param endpoint The API endpoint (example: "/users/1")
     * @return Response object containing status, body, headers
     */
    public Response get(String endpoint) {
        logger.info("═══════════════════════════════════════════════════════════");
        logger.info("REQUEST → GET {}", endpoint);
        logger.info("═══════════════════════════════════════════════════════════");
        
        try {
            Response response = given()
                    .spec(requestSpec)                    // Use prepared spec
                    .log()                                // Log the request
                    .ifValidationFails()                  // Log if validation fails
                    .when()
                    .get(endpoint)                        // GET request
                    .then()
                    .log()                                // Log the response
                    .ifValidationFails()                  // Log if validation fails
                    .extract()
                    .response();
            
            // Log response details
            logResponseDetails(response);
            
            return response;
            
        } catch (Exception e) {
            logger.error("ERROR in GET request to {}: {}", endpoint, e.getMessage());
            throw new RuntimeException("GET request failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Performs a POST request with a body.
     * 
     * Logs:
     * - Request: endpoint, method, headers, body
     * - Response: status code, response time, body preview
     * 
     * Use Case:
     * Response response = handler.post("/users", userJsonBody);
     * 
     * Real World:
     * - Create user: handler.post("/api/users", newUserJson)
     * - Submit form: handler.post("/api/forms/submit", formData)
     * - Place order: handler.post("/api/orders", orderJson)
     * 
     * Interview Question: "How do you handle POST requests with body?"
     * Answer: "Use ResponseHandler.post(endpoint, body). The handler adds headers 
     * from RequestSpec, logs the body for debugging, and captures response. If 
     * status is 201 Created, it means success. If 400, it means validation error."
     * 
     * @param endpoint The API endpoint (example: "/users")
     * @param body JSON body as String
     * @return Response object
     */
    public Response post(String endpoint, String body) {
        logger.info("═══════════════════════════════════════════════════════════");
        logger.info("REQUEST → POST {}", endpoint);
        logger.info("Request Body:\n{}", body);
        logger.info("═══════════════════════════════════════════════════════════");
        
        try {
            Response response = given()
                    .spec(requestSpec)
                    .body(body)                           // Add JSON body
                    .log()
                    .ifValidationFails()
                    .when()
                    .post(endpoint)                       // POST request
                    .then()
                    .log()
                    .ifValidationFails()
                    .extract()
                    .response();
            
            logResponseDetails(response);
            
            return response;
            
        } catch (Exception e) {
            logger.error("ERROR in POST request to {}: {}", endpoint, e.getMessage());
            logger.debug("Request body was: {}", body);
            throw new RuntimeException("POST request failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Performs a PUT request to update a resource.
     * 
     * Difference between POST and PUT:
     * - POST: Create new resource (returns 201 Created)
     * - PUT: Update existing resource (returns 200 OK)
     * 
     * Use Case:
     * Response response = handler.put("/users/1", updatedUserJson);
     * 
     * Real World:
     * - Update user profile: handler.put("/api/users/" + userId, updatedUser)
     * - Update product: handler.put("/api/products/" + productId, updatedProduct)
     * - Update order: handler.put("/api/orders/" + orderId, updatedOrder)
     * 
     * Interview Question: "What's the difference between POST and PUT?"
     * Answer: "POST creates new resources (returns 201), PUT updates existing 
     * resources (returns 200). In RequestHandler, I provide both methods 
     * for different scenarios."
     * 
     * @param endpoint The API endpoint (example: "/users/1")
     * @param body JSON body as String
     * @return Response object
     */
    public Response put(String endpoint, String body) {
        logger.info("═══════════════════════════════════════════════════════════");
        logger.info("REQUEST → PUT {}", endpoint);
        logger.info("Request Body:\n{}", body);
        logger.info("═══════════════════════════════════════════════════════════");
        
        try {
            Response response = given()
                    .spec(requestSpec)
                    .body(body)
                    .log()
                    .ifValidationFails()
                    .when()
                    .put(endpoint)                        // PUT request
                    .then()
                    .log()
                    .ifValidationFails()
                    .extract()
                    .response();
            
            logResponseDetails(response);
            
            return response;
            
        } catch (Exception e) {
            logger.error("ERROR in PUT request to {}: {}", endpoint, e.getMessage());
            throw new RuntimeException("PUT request failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Performs a DELETE request.
     * 
     * Use Case:
     * Response response = handler.delete("/users/1");
     * 
     * Real World:
     * - Delete user: handler.delete("/api/users/" + userId)
     * - Delete comment: handler.delete("/api/posts/" + postId + "/comments/" + commentId)
     * - Cancel order: handler.delete("/api/orders/" + orderId)
     * 
     * Expected Status Codes:
     * - 200 OK: Successfully deleted, returns deleted resource
     * - 204 No Content: Successfully deleted, returns nothing
     * - 404 Not Found: Resource doesn't exist
     * 
     * Interview Question: "How do you test DELETE endpoints?"
     * Answer: "Use ResponseHandler.delete(endpoint). Expected status is usually 
     * 200 or 204. I then validate that GET same endpoint returns 404."
     * 
     * @param endpoint The API endpoint (example: "/users/1")
     * @return Response object
     */
    public Response delete(String endpoint) {
        logger.info("═══════════════════════════════════════════════════════════");
        logger.info("REQUEST → DELETE {}", endpoint);
        logger.info("═══════════════════════════════════════════════════════════");
        
        try {
            Response response = given()
                    .spec(requestSpec)
                    .log()
                    .ifValidationFails()
                    .when()
                    .delete(endpoint)                     // DELETE request
                    .then()
                    .log()
                    .ifValidationFails()
                    .extract()
                    .response();
            
            logResponseDetails(response);
            
            return response;
            
        } catch (Exception e) {
            logger.error("ERROR in DELETE request to {}: {}", endpoint, e.getMessage());
            throw new RuntimeException("DELETE request failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Performs a PATCH request (partial update).
     * 
     * Difference between PUT and PATCH:
     * - PUT: Replace entire resource (must send all fields)
     * - PATCH: Partial update (send only fields to update)
     * 
     * Use Case:
     * Response response = handler.patch("/users/1", partialUpdateJson);
     * 
     * Real World:
     * - Update only email: handler.patch("/api/users/" + userId, "{\"email\": \"new@email.com\"}")
     * - Update order status: handler.patch("/api/orders/" + orderId, "{\"status\": \"shipped\"}")
     * 
     * Interview Question: "What's the difference between PUT and PATCH?"
     * Answer: "PUT replaces entire resource, must send all fields. PATCH does 
     * partial update, only includes changed fields. Example: User has 10 fields. 
     * PUT requires all 10, PATCH can send just email field."
     * 
     * @param endpoint The API endpoint (example: "/users/1")
     * @param body JSON body as String (partial data)
     * @return Response object
     */
    public Response patch(String endpoint, String body) {
        logger.info("═══════════════════════════════════════════════════════════");
        logger.info("REQUEST → PATCH {}", endpoint);
        logger.info("Request Body:\n{}", body);
        logger.info("═══════════════════════════════════════════════════════════");
        
        try {
            Response response = given()
                    .spec(requestSpec)
                    .body(body)
                    .log()
                    .ifValidationFails()
                    .when()
                    .patch(endpoint)                      // PATCH request
                    .then()
                    .log()
                    .ifValidationFails()
                    .extract()
                    .response();
            
            logResponseDetails(response);
            
            return response;
            
        } catch (Exception e) {
            logger.error("ERROR in PATCH request to {}: {}", endpoint, e.getMessage());
            throw new RuntimeException("PATCH request failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Logs important response details for debugging.
     * 
     * What Gets Logged:
     * - Status Code: Original status (200, 201, 404, 500, etc.)
     * - Response Time: How long API took to respond
     * - Content-Type: What format response is (application/json, text/html)
     * - Body Length: Size of response
     * - First 500 chars: Preview of response body (truncated for logs)
     * 
     * This is critical for debugging because:
     * - If test fails and no logs, how do you know what went wrong?
     * - Logs show exactly what API returned
     * - Response time helps identify performance issues
     * - Content-Type mismatch indicates API broken
     * 
     * Real-world example:
     * If API returns 500 error in CI/CD:
     * - Logs show: "Status: 500"
     * - Logs show: "Body: Internal Server Error"
     * - You immediately know it's server issue, not test issue
     * 
     * @param response The API response to log
     */
    private void logResponseDetails(Response response) {
        try {
            int statusCode = response.getStatusCode();
            long responseTime = response.getTime();
            String contentType = response.getHeader("Content-Type");
            String body = response.getBody().asString();
            
            logger.info("RESPONSE ← Status: {}", statusCode);
            logger.info("Response Time: {} ms", responseTime);
            logger.info("Content-Type: {}", contentType != null ? contentType : "N/A");
            logger.info("Response Body Length: {} bytes", body.length());
            
            // Log first 500 characters of response for debugging
            if (body.length() > 500) {
                logger.info("Response Body (first 500 chars):\n{}\n... (truncated)", 
                           body.substring(0, 500));
            } else {
                logger.info("Response Body:\n{}", body);
            }
            
            logger.info("═══════════════════════════════════════════════════════════");
            
        } catch (Exception e) {
            logger.error("Error logging response details: {}", e.getMessage());
        }
    }
    
    /**
     * Overloaded post method that takes an Object instead of String.
     * 
     * Use Case:
     * User user = new User("John", "john@email.com");
     * Response response = handler.post("/users", user);
     * 
     * Note: This requires Jackson dependency to serialize User to JSON.
     * We have Jackson in pom.xml already.
     * 
     * Interview Question: "How do you serialize Java objects to JSON?"
     * Answer: "Use Jackson ObjectMapper. It converts User object to JSON string. 
     * We could do it here, but for now we expect JSON strings. Later we'll 
     * add a JSON converter utility."
     * 
     * @param endpoint The API endpoint
     * @param body Object to serialize to JSON
     * @return Response object
     */
    public Response post(String endpoint, Object body) {
        // Convert object to JSON string
        // For now, just call post with toString() - we'll improve this in Step 5
        return post(endpoint, body.toString());
    }
}
