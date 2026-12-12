package skyware.product.config;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import skyware.product.error.ValidationError;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Shared authentication helper for verifying login credentials/account state
 * and formatting standard login HTTP responses across portals.
 */
@Component
@RequiredArgsConstructor
public class AuthLoginHelper {

    private final PasswordEncoder passwordEncoder;

    public void verifyPasswordAndAccountCondition(
            String rawPassword,
            String encodedPassword,
            boolean isAccountAllowed,
            String missingPasswordMessage,
            String conditionFailedMessage) {
        if (encodedPassword == null || encodedPassword.isBlank()) {
            throw new ValidationError(missingPasswordMessage);
        }
        if (!passwordEncoder.matches(rawPassword, encodedPassword)) {
            throw new ValidationError("Password is wrong");
        }
        if (!isAccountAllowed) {
            throw new ValidationError(conditionFailedMessage);
        }
    }

    public <T> ResponseEntity<Map<String, Object>> executeLogin(
            BindingResult bindingResult,
            Supplier<T> loginAction) {
        Map<String, Object> response = new HashMap<>();

        if (bindingResult.hasErrors()) {
            Map<String, String> errors = new HashMap<>();
            for (FieldError error : bindingResult.getFieldErrors()) {
                errors.put(error.getField(), error.getDefaultMessage());
            }
            response.put("message", "validation error");
            response.put("status", false);
            response.put("statusCode", 422);
            response.put("error", errors);
            return ResponseEntity.status(422).body(response);
        }

        try {
            T data = loginAction.get();
            response.put("message", "login successfully");
            response.put("status", true);
            response.put("statusCode", 200);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            response.put("message", e.getMessage());
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred during login");
            response.put("status", false);
            response.put("statusCode", 400);
            return ResponseEntity.status(400).body(response);
        }
    }
}
