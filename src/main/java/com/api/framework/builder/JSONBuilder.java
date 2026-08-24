package com.api.framework.builder;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * JSONBuilder - converts Java objects to JSON strings.
 * 
 * Purpose:
 * --------
 * ResponseHandler expects JSON strings for requests.
 * We need to convert Java objects to JSON.
 * 
 * Example:
 * User user = new UserBuilder().withName("John").withEmail("john@email.com").build();
 * String json = new JSONBuilder(user).toJSON();
 * 
 * Interview Question: "How do you convert Java objects to JSON?"
 * Answer: "Use Jackson ObjectMapper. JSONBuilder wraps it for convenience."
 * 
 * How It Works:
 * 1. ObjectMapper is supplied by Jackson library (in pom.xml)
 * 2. writeValueAsString() converts object to JSON
 * 3. Exceptions are handled and logged
 * 4. Returns formatted JSON string
 * 
 * Real World Usage:
 * ----------------
 * // Create user
 * User newUser = new UserBuilder()
 *     .withName("Jane")
 *     .withEmail("jane@email.com")
 *     .build();
 * 
 * String json = new JSONBuilder(newUser).toJSON();
 * Response response = handler.post("/users", json);
 * 
 * // Create multiple items
 * List<User> users = Arrays.asList(
 *     new UserBuilder().withName("John").withEmail("john@email.com").build(),
 *     new UserBuilder().withName("Jane").withEmail("jane@email.com").build()
 * );
 * String json = new JSONBuilder(users).toJSON();
 */
public class JSONBuilder {
    
    private static final Logger logger = LoggerFactory.getLogger(JSONBuilder.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    private final Object object;
    
    /**
     * Constructor - takes object to convert.
     * 
     * @param object Object to convert to JSON (User, List, Map, etc.)
     */
    public JSONBuilder(Object object) {
        this.object = object;
    }
    
    /**
     * Convert object to JSON string.
     * 
     * Process:
     * 1. ObjectMapper converts object to JSON
     * 2. @JsonInclude(NON_NULL) from POJO excludes null fields
     * 3. String is returned ready for API requests
     * 
     * Example:
     * User user = new User();
     * user.setName("John");
     * user.setEmail("john@email.com");
     * // Don't set phone (null)
     * 
     * String json = new JSONBuilder(user).toJSON();
     * // Result: {"name": "John", "email": "john@email.com"}
     * // Note: phone is excluded (null)
     * 
     * @return JSON string representation of object
     * @throws RuntimeException if conversion fails
     */
    public String toJSON() {
        try {
            String json = objectMapper.writeValueAsString(object);
            logger.debug("Converted object to JSON:\n{}", json);
            return json;
        } catch (JsonProcessingException e) {
            String errorMsg = "Failed to convert object to JSON: " + e.getMessage();
            logger.error(errorMsg);
            throw new RuntimeException(errorMsg, e);
        }
    }
    
    /**
     * Convert object to formatted JSON string (pretty-printed).
     * 
     * Useful for logging and debugging.
     * Adds indentation for readability.
     * 
     * Example:
     * User user = new UserBuilder().withName("John").build();
     * String prettyJson = new JSONBuilder(user).toPrettyJSON();
     * 
     * Output:
     * {
     *   "id" : null,
     *   "name" : "John",
     *   "email" : null,
     *   ...
     * }
     * 
     * @return Pretty-printed JSON string
     * @throws RuntimeException if conversion fails
     */
    public String toPrettyJSON() {
        try {
            String json = objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(object);
            logger.debug("Converted object to pretty JSON:\n{}", json);
            return json;
        } catch (JsonProcessingException e) {
            String errorMsg = "Failed to convert object to pretty JSON: " + e.getMessage();
            logger.error(errorMsg);
            throw new RuntimeException(errorMsg, e);
        }
    }
    
    /**
     * Static helper method for quick conversion.
     * 
     * Example:
     * String json = JSONBuilder.toJson(user);
     * 
     * @param object Object to convert
     * @return JSON string
     */
    public static String toJson(Object object) {
        return new JSONBuilder(object).toJSON();
    }
    
    /**
     * Static helper method for pretty JSON.
     * 
     * Example:
     * String json = JSONBuilder.toPrettyJson(user);
     * 
     * @param object Object to convert
     * @return Pretty JSON string
     */
    public static String toPrettyJson(Object object) {
        return new JSONBuilder(object).toPrettyJSON();
    }
}
