package com.api.framework;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Config class - centralized configuration management for API testing framework.
 * 
 * Purpose:
 * --------
 * Different environments (dev, qa, prod) need different configurations:
 * - Different base URLs: https://dev.api.com vs https://qa.api.com vs https://prod.api.com
 * - API keys: Each environment has different credentials
 * - Timeouts: Prod might have different timeout than dev
 * - Feature flags: Some features enabled in qa, disabled in prod
 * - Retry settings: More retries in flaky qa, fewer in stable prod
 * 
 * Without Config (Hard to maintain):
 * --------
 * BaseTest.java:
 * switch(environment) {
 *     case "dev": baseURI = "https://dev.api.com"; timeout = 3000; break;
 *     case "qa": baseURI = "https://qa.api.com"; timeout = 5000; break;
 *     case "prod": baseURI = "https://prod.api.com"; timeout = 10000; break;
 * }
 * // Scattered configuration logic
 * 
 * With Config (Clean):
 * --------
 * String baseUrl = Config.getBaseURL();  // Automatically loads right environment
 * int timeout = Config.getTimeout();
 * String apiKey = Config.getAPIKey();
 * 
 * How It Works:
 * 1. Reads from properties file (determined by environment)
 * 2. Override with environment variables (if set)
 * 3. Provide DEFAULTS if not found
 * 4. Log configuration on startup
 * 
 * Environment Selection:
 * 1. System property: -Denv=qa
 * 2. Environment variable: export ENV=qa
 * 3. Default: dev (if neither set)
 * 
 * Real-World Scenarios:
 * - CI/CD: Jenkins passes -Denv=qa during test execution
 * - Local: Developer runs with default (dev)
 * - Manual Testing: Can override with java -Denv=prod -cp ... TestClass
 * 
 * Design Pattern: Singleton + Properties Pattern
 * - Single instance manages all config (Singleton)
 * - Loads properties from file
 * - Provides getters for configuration values
 * 
 * Interview Context:
 * Q: "How do you handle different environments?"
 * A: "I use a Config class that loads environment-specific properties.
 *     Dev uses dev.properties, qa uses qa.properties, prod uses prod.properties.
 *     Environment selected via -Denv=qa system property or ENV variable."
 */
public class Config {
    
    private static final Logger logger = LoggerFactory.getLogger(Config.class);
    private static final Properties properties = new Properties();
    private static final String DEFAULT_ENV = "dev";
    private static String environment;
    
    // Static initializer: Load configuration on class load
    static {
        loadConfiguration();
    }
    
    /**
     * Load configuration from appropriate properties file.
     * 
     * Process:
     * 1. Determine environment (system property > env variable > default)
     * 2. Load default properties (base configuration)
     * 3. Load environment-specific properties (override defaults)
     * 4. Allow environment variables to override properties file
     * 5. Log loaded configuration
     */
    private static void loadConfiguration() {
        try {
            // Step 1: Determine environment
            environment = System.getProperty("env", System.getenv("ENV"));
            if (environment == null) {
                environment = DEFAULT_ENV;
            }
            environment = environment.toLowerCase().trim();
            
            logger.info("======================================");
            logger.info("Loading configuration for environment: {}", environment);
            logger.info("======================================");
            
            // Step 2: Load default properties (common to all environments)
            loadPropertiesFile("config.properties");
            
            // Step 3: Load environment-specific properties (override defaults)
            String envPropertiesFile = "config-" + environment + ".properties";
            loadPropertiesFile(envPropertiesFile);
            
            // Step 4: Allow environment variables to override (highest priority)
            loadFromEnvironmentVariables();
            
            // Step 5: Log loaded configuration
            logConfiguration();
            
        } catch (Exception e) {
            logger.error("Error loading configuration", e);
            throw new RuntimeException("Failed to load configuration: " + e.getMessage(), e);
        }
    }
    
    /**
     * Load properties from a properties file.
     * 
     * @param filename Name of properties file (looked up in classpath)
     */
    private static void loadPropertiesFile(String filename) {
        try (InputStream input = Config.class.getClassLoader()
            .getResourceAsStream(filename)) {
            
            if (input != null) {
                properties.load(input);
                logger.debug("Loaded properties from: {}", filename);
            } else {
                logger.warn("Properties file not found: {} (falling back to defaults)", filename);
            }
        } catch (IOException e) {
            logger.warn("Could not load properties file: {}", filename, e);
        }
    }
    
    /**
     * Allow environment variables to override properties file settings.
     * 
     * Naming convention: Environment variable names UPPER_CASE map to property names lower.case
     * Example: BASE_URL env var overrides base.url property
     */
    private static void loadFromEnvironmentVariables() {
        // Common configuration environment variables
        String[] envVarNames = {
            "BASE_URL", "API_KEY", "TIMEOUT", "CONNECTION_TIMEOUT",
            "READ_TIMEOUT", "WRITE_TIMEOUT", "MAX_RETRIES", "RETRY_DELAY",
            "ENABLE_REQUEST_LOGGING", "ENABLE_RESPONSE_LOGGING"
        };
        
        for (String envVar : envVarNames) {
            String value = System.getenv(envVar);
            if (value != null && !value.isEmpty()) {
                String propertyKey = envVar.toLowerCase().replace("_", ".");
                properties.put(propertyKey, value);
                logger.debug("Overridden from environment variable: {} = {}", 
                    envVar, maskSensitiveData(propertyKey, value));
            }
        }
    }
    
    /**
     * Log loaded configuration (mask sensitive data like API keys).
     */
    private static void logConfiguration() {
        logger.info("Configuration loaded successfully:");
        logger.info("  Base URL: {}", getBaseURL());
        logger.info("  Timeout (ms): {}", getTimeout());
        logger.info("  Connection Timeout (ms): {}", getConnectionTimeout());
        logger.info("  Read Timeout (ms): {}", getReadTimeout());
        logger.info("  Max Retries: {}", getMaxRetries());
        logger.info("  Request Logging: {}", isRequestLoggingEnabled());
        logger.info("  Response Logging: {}", isResponseLoggingEnabled());
    }
    
    /**
     * Mask sensitive data in logs (e.g., API keys, tokens, passwords).
     */
    private static String maskSensitiveData(String key, String value) {
        if (key.contains("key") || key.contains("token") || key.contains("password")) {
            return value.substring(0, Math.min(3, value.length())) + "***";
        }
        return value;
    }
    
    /**
     * ==================== GETTERS FOR CONFIGURATION ====================
     */
    
    /**
     * Get current environment (dev, qa, prod, etc).
     * 
     * @return Environment name
     */
    public static String getEnvironment() {
        return environment;
    }
    
    /**
     * Get base URL for API.
     * 
     * Order of preference:
     * 1. Environment variable: BASE_URL
     * 2. Properties file: base.url
     * 3. Default: http://localhost:8080
     * 
     * @return Base URL (e.g., https://qa.api.com)
     */
    public static String getBaseURL() {
        return properties.getProperty("base.url", "http://localhost:8080");
    }
    
    /**
     * Get API key for authentication.
     * 
     * @return API key (from config file or env variable)
     */
    public static String getAPIKey() {
        return properties.getProperty("api.key", "");
    }
    
    /**
     * Get request timeout in milliseconds.
     * 
     * @return Timeout (default: 5000ms)
     */
    public static int getTimeout() {
        String timeout = properties.getProperty("timeout", "5000");
        return Integer.parseInt(timeout);
    }
    
    /**
     * Get connection timeout in milliseconds.
     * 
     * @return Connection timeout (default: 3000ms)
     */
    public static int getConnectionTimeout() {
        String timeout = properties.getProperty("connection.timeout", "3000");
        return Integer.parseInt(timeout);
    }
    
    /**
     * Get read timeout in milliseconds.
     * 
     * @return Read timeout (default: 5000ms)
     */
    public static int getReadTimeout() {
        String timeout = properties.getProperty("read.timeout", "5000");
        return Integer.parseInt(timeout);
    }
    
    /**
     * Get write timeout in milliseconds.
     * 
     * @return Write timeout (default: 5000ms)
     */
    public static int getWriteTimeout() {
        String timeout = properties.getProperty("write.timeout", "5000");
        return Integer.parseInt(timeout);
    }
    
    /**
     * Get maximum number of retries for flaky tests.
     * 
     * @return Max retries (default: 3)
     */
    public static int getMaxRetries() {
        String retries = properties.getProperty("max.retries", "3");
        return Integer.parseInt(retries);
    }
    
    /**
     * Get delay between retries in milliseconds.
     * 
     * @return Retry delay (default: 1000ms)
     */
    public static int getRetryDelay() {
        String delay = properties.getProperty("retry.delay", "1000");
        return Integer.parseInt(delay);
    }
    
    /**
     * Check if request logging is enabled.
     * 
     * @return true if request logging enabled, false otherwise
     */
    public static boolean isRequestLoggingEnabled() {
        String enabled = properties.getProperty("enable.request.logging", "true");
        return Boolean.parseBoolean(enabled);
    }
    
    /**
     * Check if response logging is enabled.
     * 
     * @return true if response logging enabled, false otherwise
     */
    public static boolean isResponseLoggingEnabled() {
        String enabled = properties.getProperty("enable.response.logging", "true");
        return Boolean.parseBoolean(enabled);
    }
    
    /**
     * Get generic configuration property.
     * 
     * @param key Property key
     * @param defaultValue Default value if key not found
     * @return Property value or default
     */
    public static String getProperty(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }
    
    /**
     * Get generic configuration property as integer.
     * 
     * @param key Property key
     * @param defaultValue Default value if key not found or invalid
     * @return Property value as integer or default
     */
    public static int getPropertyAsInt(String key, int defaultValue) {
        try {
            String value = properties.getProperty(String.valueOf(key));
            return value != null ? Integer.parseInt(value) : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
    
    /**
     * Get generic configuration property as boolean.
     * 
     * @param key Property key
     * @param defaultValue Default value if key not found
     * @return Property value as boolean or default
     */
    public static boolean getPropertyAsBoolean(String key, boolean defaultValue) {
        String value = properties.getProperty(key);
        return value != null ? Boolean.parseBoolean(value) : defaultValue;
    }
    
    /**
     * ==================== UTILITY METHODS ====================
     */
    
    /**
     * Check if running in specific environment.
     * 
     * @param env Environment name to check
     * @return true if current environment matches
     */
    public static boolean isEnvironment(String env) {
        return environment.equalsIgnoreCase(env);
    }
    
    /**
     * Check if running in production.
     * 
     * @return true if environment is "prod" or "production"
     */
    public static boolean isProduction() {
        return environment.equalsIgnoreCase("prod") || 
               environment.equalsIgnoreCase("production");
    }
    
    /**
     * Check if running in QA (quality assurance).
     * 
     * @return true if environment is "qa" or "test"
     */
    public static boolean isQA() {
        return environment.equalsIgnoreCase("qa") || 
               environment.equalsIgnoreCase("test");
    }
    
    /**
     * Check if running in development.
     * 
     * @return true if environment is "dev" or "development"
     */
    public static boolean isDevelopment() {
        return environment.equalsIgnoreCase("dev") || 
               environment.equalsIgnoreCase("development");
    }
    
    /**
     * Check if running in local environment.
     * 
     * @return true if environment is "local" or base URL is localhost/127.0.0.1
     */
    public static boolean isLocal() {
        return environment.equalsIgnoreCase("local") ||
               getBaseURL().contains("localhost") ||
               getBaseURL().contains("127.0.0.1");
    }
    
    /**
     * Reload configuration (useful for tests that need to switch environments).
     */
    public static void reload() {
        logger.info("Reloading configuration...");
        properties.clear();
        loadConfiguration();
    }
    
    /**
     * Get all configuration as string for debugging.
     * 
     * @return String representation of all configuration (excludes sensitive data)
     */
    public static String getAllConfiguration() {
        StringBuilder sb = new StringBuilder();
        sb.append("\n========== CONFIGURATION DUMP ==========\n");
        sb.append("Environment: ").append(environment).append("\n");
        
        properties.forEach((key, value) -> {
            String maskedValue = maskSensitiveData((String) key, (String) value);
            sb.append(key).append(" = ").append(maskedValue).append("\n");
        });
        
        sb.append("=========================================\n");
        return sb.toString();
    }
}
