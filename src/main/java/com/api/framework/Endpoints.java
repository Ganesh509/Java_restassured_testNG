package com.api.framework;

/**
 * Endpoints class - centralized configuration for all API endpoints.
 * 
 * Purpose:
 * --------
 * All API tests use endpoints. Instead of hardcoding URLs in tests, 
 * we define them once here.
 * 
 * Benefits:
 * 1. Single source of truth - update URL once, all tests benefit
 * 2. No typos - IDE autocomplete suggests endpoints
 * 3. Easy refactoring - rename endpoint, compiler updates everywhere
 * 4. Type-safe - endpoint methods with parameters
 * 5. Version control - support /api/v1, /api/v2, etc.
 * 6. Documentation - clear what endpoints exist
 * 
 * Design Pattern: Constants/Utility Pattern
 * - All methods static (no instantiation needed)
 * - Used directly: Endpoints.GET_USER(1)
 * - Follows naming convention: HTTP_METHOD_RESOURCE
 * 
 * Example:
 * WITHOUT Endpoints (Hard to maintain):
 * handler.get("/users/1")
 * handler.get("/users/2")
 * handler.post("/users", json)
 * handler.get("/users/1/posts")
 * 
 * WITH Endpoints (Clean):
 * handler.get(Endpoints.GET_USER(1))
 * handler.get(Endpoints.GET_USER(2))
 * handler.post(Endpoints.CREATE_USER, json)
 * handler.get(Endpoints.GET_USER_POSTS(1))
 * 
 * Why This Matters:
 * ----------------
 * Real scenario: API team changes /users to /v2/users
 * Without Endpoints: Update 50+ test files
 * With Endpoints: Update ONE line in Endpoints.java
 * 
 * Interview Question: "Why use endpoint constants?"
 * Answer: "Centralized endpoint management avoids hardcoding URLs. 
 * Single source of truth makes maintenance easier and reduces typos."
 */
public class Endpoints {
    
    /**
     * ==================== USER ENDPOINTS ====================
     * APIs for user management
     */
    
    /**
     * GET all users
     * Method: GET
     * Path: /users
     * Parameters: None
     * Example: handler.get(Endpoints.GET_ALL_USERS)
     * Response: Array of users
     */
    public static final String GET_ALL_USERS = "/users";
    public static String LIST_USERS;
    
    /**
     * GET user by ID
     * Method: GET
     * Path: /users/{id}
     * Parameters: userId (required)
     * Example: handler.get(Endpoints.GET_USER(1))
     * Response: Single user object
     * Status codes: 200 OK, 404 Not Found
     */
    public static String GET_USER(int userId) {
        return String.format("/users/%d", userId);
    }
    
    /**
     * CREATE new user
     * Method: POST
     * Path: /users
     * Parameters: None (body required)
     * Example: handler.post(Endpoints.CREATE_USER, userJson)
     * Response: Created user with ID
     * Status codes: 201 Created, 400 Bad Request
     */
    public static final String CREATE_USER = "/users";
    
    /**
     * UPDATE user
     * Method: PUT
     * Path: /users/{id}
     * Parameters: userId (required)
     * Example: handler.put(Endpoints.UPDATE_USER(1), userJson)
     * Response: Updated user
     * Status codes: 200 OK, 404 Not Found
     */
    public static String UPDATE_USER(int userId) {
        return String.format("/users/%d", userId);
    }
    
    /**
     * PATCH user (partial update)
     * Method: PATCH
     * Path: /users/{id}
     * Parameters: userId (required)
     * Example: handler.patch(Endpoints.PATCH_USER(1), partialJson)
     * Response: Updated user
     * Status codes: 200 OK, 404 Not Found
     */
    public static String PATCH_USER(int userId) {
        return String.format("/users/%d", userId);
    }
    
    /**
     * DELETE user
     * Method: DELETE
     * Path: /users/{id}
     * Parameters: userId (required)
     * Example: handler.delete(Endpoints.DELETE_USER(1))
     * Response: Deleted user or empty
     * Status codes: 200 OK, 204 No Content, 404 Not Found
     */
    public static String DELETE_USER(int userId) {
        return String.format("/users/%d", userId);
    }
    
    /**
     * GET user posts
     * Method: GET
     * Path: /users/{id}/posts
     * Parameters: userId (required)
     * Example: handler.get(Endpoints.GET_USER_POSTS(1))
     * Response: Array of posts by user
     * Status codes: 200 OK, 404 Not Found
     */
    public static String GET_USER_POSTS(int userId) {
        return String.format("/users/%d/posts", userId);
    }
    
    /**
     * ==================== POST ENDPOINTS ====================
     * APIs for post management
     */
    
    /**
     * GET all posts
     * Method: GET
     * Path: /posts
     * Parameters: Optional query params (userId, _limit, _skip)
     * Example: handler.get(Endpoints.GET_ALL_POSTS)
     * Response: Array of posts
     */
    public static final String GET_ALL_POSTS = "/posts";
    
    /**
     * GET post by ID
     * Method: GET
     * Path: /posts/{id}
     * Parameters: postId (required)
     * Example: handler.get(Endpoints.GET_POST(1))
     * Response: Single post object
     * Status codes: 200 OK, 404 Not Found
     */
    public static String GET_POST(int postId) {
        return String.format("/posts/%d", postId);
    }
    
    /**
     * CREATE new post
     * Method: POST
     * Path: /posts
     * Parameters: None (body required)
     * Example: handler.post(Endpoints.CREATE_POST, postJson)
     * Response: Created post with ID
     * Status codes: 201 Created, 400 Bad Request
     */
    public static final String CREATE_POST = "/posts";
    
    /**
     * UPDATE post
     * Method: PUT
     * Path: /posts/{id}
     * Parameters: postId (required)
     * Example: handler.put(Endpoints.UPDATE_POST(1), postJson)
     * Response: Updated post
     * Status codes: 200 OK, 404 Not Found
     */
    public static String UPDATE_POST(int postId) {
        return String.format("/posts/%d", postId);
    }
    
    /**
     * PATCH post (partial update)
     * Method: PATCH
     * Path: /posts/{id}
     * Parameters: postId (required)
     * Example: handler.patch(Endpoints.PATCH_POST(1), partialJson)
     * Response: Updated post
     * Status codes: 200 OK, 404 Not Found
     */
    public static String PATCH_POST(int postId) {
        return String.format("/posts/%d", postId);
    }
    
    /**
     * DELETE post
     * Method: DELETE
     * Path: /posts/{id}
     * Parameters: postId (required)
     * Example: handler.delete(Endpoints.DELETE_POST(1))
     * Response: Deleted post or empty
     * Status codes: 200 OK, 204 No Content, 404 Not Found
     */
    public static String DELETE_POST(int postId) {
        return String.format("/posts/%d", postId);
    }
    
    /**
     * GET post comments
     * Method: GET
     * Path: /posts/{id}/comments
     * Parameters: postId (required)
     * Example: handler.get(Endpoints.GET_POST_COMMENTS(1))
     * Response: Array of comments on post
     * Status codes: 200 OK, 404 Not Found
     */
    public static String GET_POST_COMMENTS(int postId) {
        return String.format("/posts/%d/comments", postId);
    }
    
    /**
     * ==================== COMMENT ENDPOINTS ====================
     * APIs for comment management
     */
    
    /**
     * GET all comments
     * Method: GET
     * Path: /comments
     * Parameters: Optional query params (postId, _limit, _skip)
     * Example: handler.get(Endpoints.GET_ALL_COMMENTS)
     * Response: Array of comments
     */
    public static final String GET_ALL_COMMENTS = "/comments";
    
    /**
     * GET comment by ID
     * Method: GET
     * Path: /comments/{id}
     * Parameters: commentId (required)
     * Example: handler.get(Endpoints.GET_COMMENT(1))
     * Response: Single comment object
     * Status codes: 200 OK, 404 Not Found
     */
    public static String GET_COMMENT(int commentId) {
        return String.format("/comments/%d", commentId);
    }
    
    /**
     * CREATE new comment
     * Method: POST
     * Path: /comments
     * Parameters: None (body required)
     * Example: handler.post(Endpoints.CREATE_COMMENT, commentJson)
     * Response: Created comment with ID
     * Status codes: 201 Created, 400 Bad Request
     */
    public static final String CREATE_COMMENT = "/comments";
    
    /**
     * UPDATE comment
     * Method: PUT
     * Path: /comments/{id}
     * Parameters: commentId (required)
     * Example: handler.put(Endpoints.UPDATE_COMMENT(1), commentJson)
     * Response: Updated comment
     * Status codes: 200 OK, 404 Not Found
     */
    public static String UPDATE_COMMENT(int commentId) {
        return String.format("/comments/%d", commentId);
    }
    
    /**
     * DELETE comment
     * Method: DELETE
     * Path: /comments/{id}
     * Parameters: commentId (required)
     * Example: handler.delete(Endpoints.DELETE_COMMENT(1))
     * Response: Deleted comment or empty
     * Status codes: 200 OK, 204 No Content, 404 Not Found
     */
    public static String DELETE_COMMENT(int commentId) {
        return String.format("/comments/%d", commentId);
    }
    
    /**
     * ==================== UTILITY METHODS ====================
     * Helpers for common endpoint patterns
     */
    
    /**
     * Build parameterized endpoint with single parameter.
     * 
     * Useful for custom endpoints or future extensibility.
     * 
     * Example:
     * String endpoint = Endpoints.buildEndpoint("/resource/%d", 5);
     * // Returns: "/resource/5"
     * 
     * @param template Template with %d or %s placeholders
     * @param params Parameters to insert
     * @return Formatted endpoint
     */
    public static String buildEndpoint(String template, Object... params) {
        return String.format(template, params);
    }
    
    /**
     * Build endpoint with query parameters.
     * 
     * Example:
     * String endpoint = Endpoints.buildWithQuery(
     *     "/posts",
     *     "userId=1&_limit=10&_skip=0"
     * );
     * // Returns: "/posts?userId=1&_limit=10&_skip=0"
     * 
     * @param basePath Base endpoint path
     * @param queryParams Query string
     * @return Complete endpoint with query
     */
    public static String buildWithQuery(String basePath, String queryParams) {
        if (queryParams == null || queryParams.isEmpty()) {
            return basePath;
        }
        return basePath + "?" + queryParams;
    }
    
    /**
     * ==================== API VERSIONING ====================
     * Support multiple API versions
     */
    
    /**
     * API version prefix (default: empty for v1).
     * Can be overridden for v2, v3, etc.
     * 
     * Example for v2:
     * Change to: private static final String API_VERSION = "/api/v2";
     * All endpoints automatically use v2.
     */
    private static final String API_VERSION = "";  // "" = v1 by default
    
    /**
     * Get versioned endpoint.
     * 
     * Example:
     * // If API_VERSION = "/api/v2"
     * String endpoint = Endpoints.versioned(Endpoints.GET_USER(1));
     * // Returns: "/api/v2/users/1"
     * 
     * @param endpoint Endpoint without version prefix
     * @return Endpoint with version prefix
     */
    public static String versioned(String endpoint) {
        return API_VERSION + endpoint;
    }
}
