/*
 * package com.sd.tech.db;
 * 
 * 
 * import org.springframework.http.HttpStatus; import
 * org.springframework.jdbc.core.JdbcTemplate; import
 * org.springframework.web.bind.annotation.*; import
 * org.springframework.web.server.ResponseStatusException;
 * 
 * import java.util.Map;
 * 
 * @RestController
 * 
 * @RequestMapping("/api/sre/payments") public class PaymentSimulationController
 * {
 * 
 * private final JdbcTemplate jdbcTemplate;
 * 
 * public PaymentSimulationController(JdbcTemplate jdbcTemplate) {
 * this.jdbcTemplate = jdbcTemplate; }
 * 
 * @PostMapping("/simulate") public Map<String, Object> simulatePayment(
 * 
 * @RequestParam(defaultValue = "15000") int delayMs) {
 * 
 * if (delayMs < 0 || delayMs > 30000) { throw new ResponseStatusException(
 * HttpStatus.BAD_REQUEST, "delayMs must be between 0 and 30000" ); }
 * 
 * try { return jdbcTemplate.execute(connection -> { try { // Simulate a slow
 * database operation try (var statement = connection.createStatement()) {
 * statement.execute("SELECT 1"); }
 * 
 * Thread.sleep(delayMs);
 * 
 * return Map.of( "paymentStatus", "SIMULATED", "message",
 * "Database operation completed", "simulatedDelayMs", delayMs );
 * 
 * } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw
 * new RuntimeException(e); } });
 * 
 * } catch (Exception e) { throw new ResponseStatusException(
 * HttpStatus.SERVICE_UNAVAILABLE, "Payment simulation failed: " +
 * e.getMessage() ); } } }
 */