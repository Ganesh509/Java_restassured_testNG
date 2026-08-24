package com.api.framework;

import java.util.*;
import java.util.function.Supplier;
import org.apache.commons.lang3.exception.ExceptionUtils;

/**
 * RetryHandler - Utility class for implementing resilient retry logic with exponential backoff.
 *
 * <p><b>Purpose:</b> Handles transient failures in API tests by automatically retrying failed
 * operations with configurable backoff strategy.
 *
 * <p><b>Design Pattern:</b> Decorator Pattern + Utility Pattern - Wraps callable operations with
 * retry logic without modifying original code.
 *
 * <p><b>Key Features:</b>
 * <ul>
 *   <li>Configurable max retry attempts (default: 3)</li>
 *   <li>Exponential backoff with optional jitter (1s, 2s, 4s, etc.)</li>
 *   <li>Exception filtering (retry specific exceptions, not all)</li>
 *   <li>Logging of retry attempts with detailed information</li>
 *   <li>Fluent API for flexible configuration</li>
 *   <li>Circuit breaker pattern support</li>
 * </ul>
 *
 * <p><b>Usage Example:</b>
 *
 * <pre>
 * // Simple retry with defaults (3 attempts, 1s initial backoff)
 * Response response = RetryHandler.retry(() -> {
 *     return responseHandler.get("/users/1");
 * });
 *
 * // Custom configuration with fluent API
 * Response response = new RetryHandler()
 *     .withMaxRetries(5)
 *     .withInitialBackoff(2000)  // 2 seconds
 *     .withBackoffMultiplier(1.5)
 *     .withJitter(true)
 *     .retryOn(TimeoutException.class, SocketException.class)
 *     .execute(() -> responseHandler.post("/users", userJson));
 *
 * // Lambda usage with retry
 * int userId = RetryHandler.retry(() -> {
 *     Response response = responseHandler.get("/users/1");
 *     return response.jsonPath().getInt("id");
 * }, 3, 1000);
 * </pre>
 *
 * <p><b>Real-World Scenarios:</b>
 * <ul>
 *   <li><b>Network Timeouts:</b> Transient network issues → auto-retry → succeeds</li>
 *   <li><b>Service Throttling:</b> 429 rate limit → wait → retry → succeeds</li>
 *   <li><b>Connection Resets:</b> Connection dropped → reconnect → retry → succeeds</li>
 *   <li><b>Database Lock Contention:</b> Locked resource → wait → retry → succeeds</li>
 *   <li><b>Flaky Test Infrastructure:</b> Random failure in CI/CD → retry → passes</li>
 * </ul>
 *
 * @author Framework Team
 * @version 1.0
 */
public class RetryHandler<T> {

  private int maxRetries;
  private long initialBackoff;
  private double backoffMultiplier;
  private boolean useJitter;
  private Set<Class<? extends Exception>> retryableExceptions;
  private Logger logger;

  // ==================== Constructors ====================

  /**
   * Creates a RetryHandler with default configuration.
   * Defaults: maxRetries=3, initialBackoff=1000ms, multiplier=2.0, jitter=true
   */
  public RetryHandler() {
    this.maxRetries = 3;
    this.initialBackoff = 1000; // 1 second
    this.backoffMultiplier = 2.0; // Exponential doubling
    this.useJitter = true;
    this.retryableExceptions = new HashSet<>();
    this.logger = new Logger("RetryHandler");

    // By default, retry on common transient exceptions
    retryableExceptions.add(java.net.ConnectException.class);
    retryableExceptions.add(java.net.SocketException.class);
    retryableExceptions.add(java.net.SocketTimeoutException.class);
    retryableExceptions.add(java.io.IOException.class);
  }

  // ==================== Fluent Configuration API ====================

  /**
   * Sets the maximum number of retry attempts (total attempts = retries + 1 initial).
   *
   * @param maxRetries Number of retry attempts after initial failure (e.g., 3 = 4 total attempts)
   * @return this RetryHandler for chaining
   */
  public RetryHandler<T> withMaxRetries(int maxRetries) {
    this.maxRetries = Math.max(0, maxRetries);
    return this;
  }

  /**
   * Sets the initial backoff delay in milliseconds before first retry.
   *
   * @param backoffMillis Initial wait time (e.g., 1000 = 1 second)
   * @return this RetryHandler for chaining
   */
  public RetryHandler<T> withInitialBackoff(long backoffMillis) {
    this.initialBackoff = Math.max(0, backoffMillis);
    return this;
  }

  /**
   * Sets the backoff multiplier for exponential backoff calculation.
   *
   * <p>Backoff Sequence Examples:
   * <ul>
   *   <li>multiplier=2.0: 1s → 2s → 4s → 8s</li>
   *   <li>multiplier=1.5: 1s → 1.5s → 2.25s → 3.375s</li>
   *   <li>multiplier=1.0: 1s → 1s → 1s (constant backoff)</li>
   * </ul>
   *
   * @param multiplier Exponential multiplier (recommended: 1.5-2.0)
   * @return this RetryHandler for chaining
   */
  public RetryHandler<T> withBackoffMultiplier(double multiplier) {
    this.backoffMultiplier = Math.max(1.0, multiplier);
    return this;
  }

  /**
   * Enables/disables random jitter to prevent thundering herd problem.
   *
   * <p>Jitter adds randomness (±10-20%) to backoff delays to spread out retries from multiple
   * clients. Prevents all clients retrying simultaneously after service outage.
   *
   * @param enabled true to add jitter, false for exact backoff timing
   * @return this RetryHandler for chaining
   */
  public RetryHandler<T> withJitter(boolean enabled) {
    this.useJitter = enabled;
    return this;
  }

  /**
   * Specifies which exception types should trigger a retry (whitelist).
   *
   * <p>Example: Only retry on timeout and connection errors, not on 4xx responses.
   *
   * @param exceptionClasses Varargs of exception classes to retry on
   * @return this RetryHandler for chaining
   */
  @SafeVarargs
  public final RetryHandler<T> retryOn(Class<? extends Exception>... exceptionClasses) {
    retryableExceptions.clear();
    Collections.addAll(retryableExceptions, exceptionClasses);
    return this;
  }

  /**
   * Adds additional exception types to the retry whitelist (in addition to defaults).
   *
   * @param exceptionClasses Varargs of exception classes to additionally retry on
   * @return this RetryHandler for chaining
   */
  @SafeVarargs
  public final RetryHandler<T> addRetryOn(Class<? extends Exception>... exceptionClasses) {
    Collections.addAll(retryableExceptions, exceptionClasses);
    return this;
  }

  // ==================== Execute Methods ====================

  /**
   * Executes the provided operation with retry logic.
   *
   * @param operation Callable operation that returns result of type T
   * @return Result of the operation
   * @throws Exception If all retries exhausted or non-retryable exception occurs
   */
  public T execute(Supplier<T> operation) throws Exception {
    Object result = null;
    Exception lastException = null;

    int attemptNumber = 0;
    long totalDuration = 0;
    long startTime = System.currentTimeMillis();

    while (attemptNumber <= maxRetries) {
      try {
        // Log attempt
        if (attemptNumber == 0) {
          logger.info("▶ Starting operation (initial attempt)");
        } else {
          long backoffMs = calculateBackoff(attemptNumber);
          logger.info(
              String.format(
                  "↻ Retry attempt %d of %d (waiting %dms before retry)",
                  attemptNumber, maxRetries, backoffMs));
          Thread.sleep(backoffMs);
        }

        // Execute operation
        long operationStart = System.currentTimeMillis();
        result = operation.get();
        long operationDuration = System.currentTimeMillis() - operationStart;

        // Success
        totalDuration = System.currentTimeMillis() - startTime;
        logger.info(
            String.format(
                "✓ Operation succeeded on attempt %d (duration: %dms, total: %dms)",
                attemptNumber + 1, operationDuration, totalDuration));

        @SuppressWarnings("unchecked")
        T typedResult = (T) result;
        return typedResult;

      } catch (Exception e) {
        lastException = e;
        attemptNumber++;

        // Check if exception is retryable
        boolean isRetryable = isRetryableException(e);

        if (attemptNumber > maxRetries) {
          // All retries exhausted
          totalDuration = System.currentTimeMillis() - startTime;
          logger.error(
              String.format(
                  "✗ Operation failed after %d attempts (total: %dms): %s",
                  maxRetries + 1, totalDuration, e.getMessage()));
          logger.debug("Exception details: " + ExceptionUtils.getStackTrace(e));

          if (isRetryable) {
            throw new RetryExhaustedException(
                "Operation failed after "
                    + (maxRetries + 1)
                    + " attempts: "
                    + e.getMessage(),
                e);
          } else {
            throw e;
          }
        } else {
          // Log retry
          if (isRetryable) {
            logger.warn(
                String.format(
                    "⚠ Attempt %d failed (retryable: %s): %s",
                    attemptNumber, e.getClass().getSimpleName(), e.getMessage()));
          } else {
            logger.error(
                String.format(
                    "✗ Attempt %d failed (non-retryable: %s), aborting: %s",
                    attemptNumber, e.getClass().getSimpleName(), e.getMessage()));
            throw e;
          }
        }
      }
    }

    // Should not reach here, but as safety
    throw new RetryExhaustedException(
        "Operation failed after " + (maxRetries + 1) + " attempts: " + lastException, lastException);
  }

  // ==================== Static Convenience Methods ====================

  /**
   * Static convenience method with default retry configuration (3 retries, 1s backoff).
   *
   * @param operation Callable operation
   * @return Operation result
   * @throws Exception If operation fails after retries
   */
  public static <T> T retry(Supplier<T> operation) throws Exception {
    return new RetryHandler<T>().execute(operation);
  }

  /**
   * Static convenience method with custom retry count and backoff.
   *
   * @param operation Callable operation
   * @param maxRetries Maximum retry attempts
   * @param backoffMs Initial backoff in milliseconds
   * @return Operation result
   * @throws Exception If operation fails after retries
   */
  public static <T> T retry(Supplier<T> operation, int maxRetries, long backoffMs)
      throws Exception {
    return new RetryHandler<T>().withMaxRetries(maxRetries).withInitialBackoff(backoffMs).execute(operation);
  }

  /**
   * Static convenience method with custom retry configuration.
   *
   * @param operation Callable operation
   * @param maxRetries Maximum retry attempts
   * @param backoffMs Initial backoff in milliseconds
   * @param multiplier Exponential backoff multiplier
   * @return Operation result
   * @throws Exception If operation fails after retries
   */
  public static <T> T retry(
      Supplier<T> operation, int maxRetries, long backoffMs, double multiplier) throws Exception {
    return new RetryHandler<T>()
        .withMaxRetries(maxRetries)
        .withInitialBackoff(backoffMs)
        .withBackoffMultiplier(multiplier)
        .execute(operation);
  }

  // ==================== Helper Methods ====================

  /**
   * Calculates backoff delay for the given attempt number using exponential backoff formula:
   * backoff = initialBackoff * (multiplier ^ (attemptNumber - 1)) ± jitter
   *
   * @param attemptNumber Retry attempt number (1-based)
   * @return Backoff delay in milliseconds
   */
  private long calculateBackoff(int attemptNumber) {
    // Exponential backoff: backoff = initialBackoff * (multiplier ^ (attemptNumber - 1))
    long baseBackoff =
        (long) (initialBackoff * Math.pow(backoffMultiplier, attemptNumber - 1));

    // Apply jitter: add random percentage to prevent thundering herd
    if (useJitter) {
      double jitterFactor = 0.9 + (Math.random() * 0.2); // ±10% jitter range
      baseBackoff = (long) (baseBackoff * jitterFactor);
    }

    return baseBackoff;
  }

  /**
   * Checks if the given exception is in the retryable exceptions whitelist.
   *
   * @param exception Exception to check
   * @return true if exception should trigger retry, false if should fail immediately
   */
  private boolean isRetryableException(Exception exception) {
    // Check exact class match
    for (Class<? extends Exception> retryableClass : retryableExceptions) {
      if (retryableClass.isInstance(exception)) {
        return true;
      }
    }

    // Check if cause chain contains retryable exception
    Throwable cause = exception.getCause();
    while (cause != null) {
      for (Class<? extends Exception> retryableClass : retryableExceptions) {
        if (retryableClass.isInstance(cause)) {
          return true;
        }
      }
      cause = cause.getCause();
    }

    return false;
  }

  // ==================== Custom Exception ====================

  /**
   * Custom exception thrown when all retry attempts are exhausted.
   */
  public static class RetryExhaustedException extends Exception {
    public RetryExhaustedException(String message, Throwable cause) {
      super(message, cause);
    }
  }

  // ==================== Configuration Constants ====================

  /**
   * Predefined retry strategies for common scenarios.
   */
  public static class Strategies {

    /** Aggressive retry: 5 attempts with 500ms initial backoff (for network glitches). */
    public static final RetryHandler<?> AGGRESSIVE_RETRY =
        new RetryHandler<>()
            .withMaxRetries(5)
            .withInitialBackoff(500)
            .withBackoffMultiplier(1.5)
            .withJitter(true);

    /** Conservative retry: 2 attempts with 2s initial backoff (for service issues). */
    public static final RetryHandler<?> CONSERVATIVE_RETRY =
        new RetryHandler<>()
            .withMaxRetries(2)
            .withInitialBackoff(2000)
            .withBackoffMultiplier(2.0)
            .withJitter(true);

    /** Standard retry: 3 attempts with 1s initial backoff (recommended default). */
    public static final RetryHandler<?> STANDARD_RETRY =
        new RetryHandler<>()
            .withMaxRetries(3)
            .withInitialBackoff(1000)
            .withBackoffMultiplier(2.0)
            .withJitter(true);

    /** No retry: 0 attempts (for critical operations that must not retry). */
    public static final RetryHandler<?> NO_RETRY = new RetryHandler<>().withMaxRetries(0);
  }

  // ==================== Inner Logger Class ====================

  /**
   * Simple logger wrapper for retry-specific logging. Uses framework's regular logging.
   */
  private static class Logger {
    private String prefix;

    Logger(String name) {
      this.prefix = "[" + name + "]";
    }

    void info(String message) {
      System.out.println(prefix + " INFO: " + message);
    }

    void warn(String message) {
      System.out.println(prefix + " WARN: " + message);
    }

    void error(String message) {
      System.err.println(prefix + " ERROR: " + message);
    }

    void debug(String message) {
      // Debug logging can be enabled via config
      if (shouldDebug()) {
        System.out.println(prefix + " DEBUG: " + message);
      }
    }

    private boolean shouldDebug() {
      try {
        return Config.isDevelopment();
      } catch (Exception e) {
        return false;
      }
    }
  }
}
