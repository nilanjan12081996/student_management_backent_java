package skyware.product.skywareapi.company.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.*;
import skyware.product.config.AuthLoginHelper;
import skyware.product.error.ValidationError;
import skyware.product.skywareapi.company.dto.CompanyActivateRequestDto;
import skyware.product.skywareapi.company.dto.CompanyRegisterRequestDto;
import skyware.product.skywareapi.company.dto.CompanyResponseDto;
import skyware.product.skywareapi.company.dto.CompanyUpdateRequestDto;
import skyware.product.skywareapi.company.dto.CompanyVerifyOtpRequestDto;
import skyware.product.skywareapi.company.service.CompanyService;
import skyware.product.skywareapi.superadmin.dto.LoginPayloadDto;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/skyware/api/company", "/skyware/api/organaisation"})
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService companyService;
    private final AuthLoginHelper authLoginHelper;

    @PostMapping("/login")
    public ResponseEntity<?> loginCompany(@Valid @RequestBody LoginPayloadDto loginPayloadDto, BindingResult bindingResult) {
        return authLoginHelper.executeLogin(bindingResult, () -> companyService.login(loginPayloadDto));
    }

    @PostMapping("/register")
    public ResponseEntity<?> registerCompany(@Valid @RequestBody CompanyRegisterRequestDto registerDto, BindingResult bindingResult) {
        Map<String, Object> response = new HashMap<>();

        boolean missingPassword = registerDto.getPassword() == null || registerDto.getPassword().isBlank();
        if (bindingResult.hasErrors() || missingPassword) {
            Map<String, String> errors = new HashMap<>();
            for (FieldError error : bindingResult.getFieldErrors()) {
                errors.put(error.getField(), error.getDefaultMessage());
            }
            if (missingPassword) {
                errors.put("password", "Password is required");
            }
            response.put("message", "validation error");
            response.put("status", false);
            response.put("statusCode", 422);
            response.put("error", errors);
            return ResponseEntity.status(422).body(response);
        }

        try {
            CompanyResponseDto companyResponseDto = companyService.register(registerDto);
            response.put("message", "Company registered successfully. An OTP has been sent to your email.");
            response.put("status", true);
            response.put("statusCode", 201);
            response.put("data", companyResponseDto);
            return ResponseEntity.status(201).body(response);
        } catch (ValidationError e) {
            response.put("message", e.getMessage());
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred");
            response.put("status", false);
            response.put("statusCode", 400);
            return ResponseEntity.status(400).body(response);
        }
    }

    @PostMapping({"/add", "/create"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> addCompanyBySuperAdmin(
            @Valid @RequestBody CompanyRegisterRequestDto registerDto,
            BindingResult bindingResult) {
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
            CompanyResponseDto companyResponseDto = companyService.createCompanyBySuperAdmin(registerDto);
            response.put("message", "Company added successfully by SuperAdmin (created_by_superadmin = 1, admin_approve = 1)");
            response.put("status", true);
            response.put("statusCode", 201);
            response.put("data", companyResponseDto);
            return ResponseEntity.status(201).body(response);
        } catch (ValidationError e) {
            response.put("message", e.getMessage());
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred");
            response.put("status", false);
            response.put("statusCode", 400);
            return ResponseEntity.status(400).body(response);
        }
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@Valid @RequestBody CompanyVerifyOtpRequestDto verifyOtpDto, BindingResult bindingResult) {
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
            CompanyResponseDto companyResponseDto = companyService.verifyOtp(verifyOtpDto);
            String token = companyService.generateActivationToken(companyResponseDto.getEmail());
            String activationLink = companyService.getActivationLink(token);

            response.put("message", "OTP verified successfully. Company registration completed.");
            response.put("status", true);
            response.put("statusCode", 200);
            response.put("activationToken", token);
            response.put("activationLink", activationLink);
            response.put("data", companyResponseDto);
            return ResponseEntity.status(200).body(response);
        } catch (ValidationError e) {
            response.put("message", e.getMessage());
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred");
            response.put("status", false);
            response.put("statusCode", 400);
            return ResponseEntity.status(400).body(response);
        }
    }

    @PostMapping("/activate")
    public ResponseEntity<?> activateCompanyPost(@RequestBody(required = false) CompanyActivateRequestDto activateDto) {
        Map<String, Object> response = new HashMap<>();
        String identifier = null;
        if (activateDto != null) {
            if (activateDto.getToken() != null && !activateDto.getToken().trim().isEmpty()) {
                identifier = activateDto.getToken().trim();
            } else if (activateDto.getEmail() != null && !activateDto.getEmail().trim().isEmpty()) {
                identifier = activateDto.getEmail().trim();
            }
        }

        if (identifier == null) {
            response.put("message", "Email or activation token is required in request body (e.g. {\"email\": \"user@example.com\"})");
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        }

        try {
            var result = companyService.activateCompany(identifier);
            response.put("statusCode", 200);
            response.put("status", true);
            response.put("message", result.getMessage());
            response.put("alreadyActivated", !result.isNewlyActivated());
            response.put("data", result.getCompany());
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            response.put("statusCode", 422);
            response.put("status", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("statusCode", 400);
            response.put("status", false);
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred during activation");
            return ResponseEntity.status(400).body(response);
        }
    }

    @GetMapping("/activate")
    public ResponseEntity<?> activateCompany(
            @RequestParam(value = "token", required = false) String token,
            @RequestParam(value = "email", required = false) String email,
            @RequestParam(value = "format", required = false) String format,
            @RequestHeader(value = "Accept", required = false) String acceptHeader) {

        String identifier = (token != null && !token.trim().isEmpty()) ? token.trim() : email;

        // Determine if request comes from web browser vs API/Postman
        boolean isBrowserRequest = acceptHeader != null && acceptHeader.contains("text/html") && !acceptHeader.contains("application/json");
        if ("json".equalsIgnoreCase(format)) {
            isBrowserRequest = false;
        } else if ("html".equalsIgnoreCase(format)) {
            isBrowserRequest = true;
        }

        if (identifier == null || identifier.trim().isEmpty()) {
            if (!isBrowserRequest) {
                Map<String, Object> response = new HashMap<>();
                response.put("statusCode", 422);
                response.put("status", false);
                response.put("message", "Token or email query parameter is required (e.g. ?email=user@example.com or ?token=...)");
                return ResponseEntity.status(422).body(response);
            }
            return ResponseEntity.status(422).contentType(org.springframework.http.MediaType.TEXT_HTML)
                    .body("<html><body style='font-family: sans-serif; text-align: center; padding: 50px;'><h2>Missing token or email parameter</h2></body></html>");
        }

        try {
            var result = companyService.activateCompany(identifier);

            if (!isBrowserRequest) {
                Map<String, Object> response = new HashMap<>();
                response.put("statusCode", 200);
                response.put("status", true);
                response.put("message", result.getMessage());
                response.put("alreadyActivated", !result.isNewlyActivated());
                response.put("data", result.getCompany());
                return ResponseEntity.ok(response);
            }

            // HTML page for browser clicks from email button
            String title = result.isNewlyActivated() ? "Account Activated Successfully!" : "Account Already Activated!";
            String subtitle = result.isNewlyActivated()
                    ? "Congratulations! Your company account has been successfully activated (status = 1)."
                    : "Your company account is already active and verified.";
            String badgeColor = result.isNewlyActivated() ? "#28a745" : "#17a2b8";
            String icon = result.isNewlyActivated() ? "&#10004;" : "&#9432;";

            String html = "<!DOCTYPE html><html><head><meta charset='UTF-8'><title>" + title + "</title>"
                    + "<style>"
                    + "body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background: #f4f6f9; display: flex; justify-content: center; align-items: center; min-height: 100vh; margin: 0; }"
                    + ".card { background: #ffffff; padding: 45px 35px; border-radius: 12px; box-shadow: 0 8px 24px rgba(0,0,0,0.08); text-align: center; max-width: 480px; width: 90%; }"
                    + ".icon { width: 75px; height: 75px; border-radius: 50%; background: " + badgeColor + "; color: #ffffff; font-size: 38px; margin: 0 auto 20px; display: flex; align-items: center; justify-content: center; }"
                    + "h1 { color: #2c3e50; font-size: 24px; margin-bottom: 12px; font-weight: 600; }"
                    + "p { color: #6c757d; font-size: 15px; line-height: 1.6; margin-bottom: 25px; }"
                    + ".status-badge { display: inline-block; padding: 6px 16px; background: " + (result.isNewlyActivated() ? "#e8f5e9" : "#e1f5fe") + "; color: " + badgeColor + "; border-radius: 20px; font-size: 13px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.5px; }"
                    + "</style></head><body>"
                    + "<div class='card'>"
                    + "<div class='icon'>" + icon + "</div>"
                    + "<h1>" + title + "</h1>"
                    + "<p>" + subtitle + "</p>"
                    + "<span class='status-badge'>" + result.getMessage() + "</span>"
                    + "</div>"
                    + "</body></html>";

            return ResponseEntity.ok().contentType(org.springframework.http.MediaType.TEXT_HTML).body(html);

        } catch (ValidationError e) {
            if (!isBrowserRequest) {
                Map<String, Object> response = new HashMap<>();
                response.put("statusCode", 422);
                response.put("status", false);
                response.put("message", e.getMessage());
                return ResponseEntity.status(422).body(response);
            }
            String html = "<!DOCTYPE html><html><head><meta charset='UTF-8'><title>Activation Failed</title>"
                    + "<style>"
                    + "body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background: #f4f6f9; display: flex; justify-content: center; align-items: center; min-height: 100vh; margin: 0; }"
                    + ".card { background: #ffffff; padding: 45px 35px; border-radius: 12px; box-shadow: 0 8px 24px rgba(0,0,0,0.08); text-align: center; max-width: 480px; width: 90%; }"
                    + ".icon { width: 75px; height: 75px; border-radius: 50%; background: #dc3545; color: #ffffff; font-size: 38px; margin: 0 auto 20px; display: flex; align-items: center; justify-content: center; }"
                    + "h1 { color: #dc3545; font-size: 24px; margin-bottom: 12px; font-weight: 600; }"
                    + "p { color: #6c757d; font-size: 15px; line-height: 1.6; }"
                    + "</style></head><body>"
                    + "<div class='card'>"
                    + "<div class='icon'>&#10006;</div>"
                    + "<h1>Activation Failed</h1>"
                    + "<p>" + e.getMessage() + "</p>"
                    + "</div>"
                    + "</body></html>";
            return ResponseEntity.status(422).contentType(org.springframework.http.MediaType.TEXT_HTML).body(html);

        } catch (Exception e) {
            if (!isBrowserRequest) {
                Map<String, Object> response = new HashMap<>();
                response.put("statusCode", 400);
                response.put("status", false);
                response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred during activation");
                return ResponseEntity.status(400).body(response);
            }
            String html = "<html><body style='text-align:center; padding: 50px; font-family: sans-serif;'><h1 style='color: #dc3545;'>An error occurred during activation</h1></body></html>";
            return ResponseEntity.status(400).contentType(org.springframework.http.MediaType.TEXT_HTML).body(html);
        }
    }

    @PostMapping("/send-activation-email")
    public ResponseEntity<?> sendActivationEmail(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        if (email == null || email.trim().isEmpty()) {
            Map<String, Object> response = new HashMap<>();
            response.put("statusCode", 422);
            response.put("status", false);
            response.put("message", "Email is required");
            return ResponseEntity.status(422).body(response);
        }
        try {
            companyService.sendActivationEmailByEmail(email);
            Map<String, Object> response = new HashMap<>();
            response.put("statusCode", 200);
            response.put("status", true);
            response.put("message", "Activation email with button sent successfully.");
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            Map<String, Object> response = new HashMap<>();
            response.put("statusCode", 422);
            response.put("status", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("statusCode", 400);
            response.put("status", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(400).body(response);
        }
    }

    @GetMapping({"", "/list", "/all"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getAllCompanies(
            @RequestParam(value = "admin_approve", required = false) Integer adminApproveSnake,
            @RequestParam(value = "adminApprove", required = false) Integer adminApproveCamel,
            @RequestParam(value = "status", required = false) Integer status) {
        Integer targetAdminApprove = adminApproveSnake != null ? adminApproveSnake : adminApproveCamel;
        try {
            List<CompanyResponseDto> companies;
            String message;
            if (targetAdminApprove != null) {
                companies = companyService.getCompaniesByAdminApprove(targetAdminApprove);
                message = "Companies with admin_approve = " + targetAdminApprove + " fetched successfully";
            } else if (status != null) {
                companies = companyService.getCompaniesByStatus(status);
                message = "Companies with status = " + status + " fetched successfully";
            } else {
                companies = companyService.getAllCompanies();
                message = "Company list fetched successfully";
            }
            return buildCompanyListResponse(companies, message);
        } catch (Exception e) {
            return buildCompanyListError(e, "An unexpected error occurred while fetching company list");
        }
    }

    @GetMapping({"/active", "/active-list"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getActiveCompanies() {
        try {
            List<CompanyResponseDto> companies = companyService.getCompaniesByStatus(1);
            return buildCompanyListResponse(companies, "Active company list (status = 1) fetched successfully");
        } catch (Exception e) {
            return buildCompanyListError(e, "An unexpected error occurred while fetching active company list");
        }
    }

    @GetMapping({"/inactive", "/inactive-list"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getInactiveCompanies() {
        try {
            List<CompanyResponseDto> companies = companyService.getCompaniesByStatus(0);
            return buildCompanyListResponse(companies, "Inactive company list (status = 0) fetched successfully");
        } catch (Exception e) {
            return buildCompanyListError(e, "An unexpected error occurred while fetching inactive company list");
        }
    }

    @GetMapping({"/approved", "/admin-approved", "/admin-approve-active"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getApprovedCompanies() {
        try {
            List<CompanyResponseDto> companies = companyService.getCompaniesByAdminApprove(1);
            return buildCompanyListResponse(companies, "Admin approved company list (admin_approve = 1) fetched successfully");
        } catch (Exception e) {
            return buildCompanyListError(e, "An unexpected error occurred while fetching approved company list");
        }
    }

    @GetMapping({"/pending-approval", "/unapproved", "/admin-approve-pending", "/pending"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getUnapprovedCompanies() {
        try {
            List<CompanyResponseDto> companies = companyService.getCompaniesByAdminApprove(0);
            return buildCompanyListResponse(companies, "Pending admin-approval (admin_approve = 0) company list fetched successfully");
<<<<<<< HEAD
        } catch (Exception e) {
            return buildCompanyListError(e, "An unexpected error occurred while fetching unapproved company list");
=======
        } catch (Exception e) {
            return buildCompanyListError(e, "An unexpected error occurred while fetching unapproved company list");
        }
    }

    @GetMapping({"/count", "/total"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getTotalCompaniesCount() {
        try {
            long totalCompanies = companyService.getTotalCompaniesCount();
            Map<String, Object> response = new HashMap<>();
            response.put("statusCode", 200);
            response.put("status", true);
            response.put("message", "Total companies count fetched successfully");
            response.put("totalCompanies", totalCompanies);
            response.put("data", Map.of("totalCompanies", totalCompanies));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return buildCompanyListError(e, "An unexpected error occurred while fetching total companies count");
>>>>>>> c664b45742dbbbadad1910a7b9c73d42180d7d0c
        }
    }

    private ResponseEntity<?> buildCompanyListResponse(List<CompanyResponseDto> companies, String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("statusCode", 200);
        response.put("status", true);
        response.put("message", message);
        response.put("totalCompanies", companies.size());
        response.put("data", companies);
        return ResponseEntity.ok(response);
    }

    private ResponseEntity<?> buildCompanyListError(Exception e, String fallbackMessage) {
        Map<String, Object> response = new HashMap<>();
        response.put("statusCode", 400);
        response.put("status", false);
        response.put("message", e.getMessage() != null ? e.getMessage() : fallbackMessage);
        return ResponseEntity.status(400).body(response);
    }

    @PatchMapping(value = {"/toggle-status/{id}", "/status/{id}", "/{id}/toggle-status"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> toggleCompanyStatus(@PathVariable("id") Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            CompanyResponseDto updatedCompany = companyService.toggleCompanyStatus(id);
            response.put("statusCode", 200);
            response.put("status", true);
            response.put("message", "Company status toggled successfully to " + updatedCompany.getStatus());
            response.put("currentStatus", updatedCompany.getStatus());
            response.put("data", updatedCompany);
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            response.put("statusCode", 422);
            response.put("status", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("statusCode", 400);
            response.put("status", false);
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred while toggling status");
            return ResponseEntity.status(400).body(response);
        }
    }

    @PatchMapping("/toggle-status")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> toggleCompanyStatusByParam(
            @RequestParam(value = "id", required = false) Long queryId,
            @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> response = new HashMap<>();
        Long targetId = queryId;
        if (targetId == null && body != null && body.get("id") != null) {
            try {
                targetId = Long.valueOf(body.get("id").toString());
            } catch (Exception ignored) {}
        }
        if (targetId == null) {
            response.put("statusCode", 422);
            response.put("status", false);
            response.put("message", "Company id parameter is required (e.g. ?id=12)");
            return ResponseEntity.status(422).body(response);
        }
        try {
            CompanyResponseDto updatedCompany = companyService.toggleCompanyStatus(targetId);
            response.put("statusCode", 200);
            response.put("status", true);
            response.put("message", "Company status toggled successfully to " + updatedCompany.getStatus());
            response.put("currentStatus", updatedCompany.getStatus());
            response.put("data", updatedCompany);
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            response.put("statusCode", 422);
            response.put("status", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("statusCode", 400);
            response.put("status", false);
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred while toggling status");
            return ResponseEntity.status(400).body(response);
        }
    }

    @RequestMapping(
            value = {"/approve/{id}", "/admin-approve/{id}", "/{id}/approve", "/{id}/admin-approve"},
            method = {RequestMethod.PATCH, RequestMethod.POST, RequestMethod.PUT}
    )
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> approveCompanyById(@PathVariable("id") Long id) {
        return processApprove(id);
    }

    @RequestMapping(
            value = {"/approve", "/admin-approve"},
            method = {RequestMethod.PATCH, RequestMethod.POST, RequestMethod.PUT}
    )
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> approveCompanyByParam(
            @RequestParam(value = "id", required = false) Long queryId,
            @RequestParam(value = "companyId", required = false) Long queryCompanyId,
            @RequestParam(value = "company_id", required = false) Long queryCompanyIdSnake,
            @RequestBody(required = false) Map<String, Object> body) {

        Long targetId = queryId != null ? queryId : (queryCompanyId != null ? queryCompanyId : queryCompanyIdSnake);

        if (targetId == null && body != null) {
            Object idObj = body.get("id");
            if (idObj == null) idObj = body.get("companyId");
            if (idObj == null) idObj = body.get("company_id");
            if (idObj != null) {
                try {
                    targetId = Long.valueOf(idObj.toString().trim());
                } catch (Exception ignored) {}
            }
        }

        return processApprove(targetId);
    }

    private ResponseEntity<?> processApprove(Long id) {
        Map<String, Object> response = new HashMap<>();

        if (id == null) {
            response.put("statusCode", 422);
            response.put("status", false);
            response.put("message", "Company ID is required to approve company (e.g. ?id=12 or /approve/12)");
            return ResponseEntity.status(422).body(response);
        }

        try {
            CompanyResponseDto approvedCompany = companyService.approveCompany(id);
            response.put("statusCode", 200);
            response.put("status", true);
            response.put("message", "Company approved successfully. admin_approve set to 1.");
            response.put("data", approvedCompany);
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            response.put("statusCode", 422);
            response.put("status", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("statusCode", 400);
            response.put("status", false);
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred while approving company");
            return ResponseEntity.status(400).body(response);
        }
    }

    @GetMapping({"/details/{id}", "/get/{id}", "/{id}"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getCompanyDetails(@PathVariable("id") Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            CompanyResponseDto company = companyService.getCompanyById(id);
            response.put("statusCode", 200);
            response.put("status", true);
            response.put("message", "Company details fetched successfully");
            response.put("data", company);
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            response.put("statusCode", 422);
            response.put("status", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("statusCode", 400);
            response.put("status", false);
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred while fetching company");
            return ResponseEntity.status(400).body(response);
        }
    }

    @RequestMapping(
            value = {"/update/{id}", "/{id}/update", "/edit/{id}"},
            method = {RequestMethod.PUT, RequestMethod.POST, RequestMethod.PATCH}
    )
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> updateCompanyById(
            @PathVariable("id") Long id,
            @RequestBody(required = false) CompanyUpdateRequestDto updateDto) {
        return processUpdate(id, updateDto);
    }

    @RequestMapping(
            value = "/update",
            method = {RequestMethod.PUT, RequestMethod.POST, RequestMethod.PATCH}
    )
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> updateCompanyByParam(
            @RequestParam(value = "id", required = false) Long queryId,
            @RequestParam(value = "companyId", required = false) Long queryCompanyId,
            @RequestParam(value = "company_id", required = false) Long queryCompanyIdSnake,
            @RequestBody(required = false) CompanyUpdateRequestDto updateDto) {

        Long targetId = queryId != null ? queryId : (queryCompanyId != null ? queryCompanyId : queryCompanyIdSnake);
        if (targetId == null && updateDto != null && updateDto.getId() != null) {
            targetId = updateDto.getId();
        }
        return processUpdate(targetId, updateDto);
    }

    private ResponseEntity<?> processUpdate(Long id, CompanyUpdateRequestDto updateDto) {
        Map<String, Object> response = new HashMap<>();

        if (id == null) {
            response.put("message", "Company ID is required to update company (e.g. /update/1 or ?id=1)");
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        }

        if (updateDto == null) {
            response.put("message", "Request body is required for updating company");
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        }

        try {
            CompanyResponseDto updatedCompany = companyService.updateCompany(id, updateDto);
            response.put("message", "Company updated successfully by SuperAdmin");
            response.put("status", true);
            response.put("statusCode", 200);
            response.put("data", updatedCompany);
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            response.put("message", e.getMessage());
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred while updating company");
            response.put("status", false);
            response.put("statusCode", 400);
            return ResponseEntity.status(400).body(response);
        }
    }

    @RequestMapping(
            value = {"/delete/{id}", "/{id}/delete", "/{id}"},
            method = {RequestMethod.DELETE, RequestMethod.POST}
    )
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> deleteCompanyById(@PathVariable("id") Long id) {
        return processDelete(id);
    }

    @RequestMapping(
            value = "/delete",
            method = {RequestMethod.DELETE, RequestMethod.POST}
    )
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> deleteCompanyByParam(
            @RequestParam(value = "id", required = false) Long queryId,
            @RequestParam(value = "companyId", required = false) Long queryCompanyId,
            @RequestParam(value = "company_id", required = false) Long queryCompanyIdSnake,
            @RequestBody(required = false) Map<String, Object> body) {

        Long targetId = queryId != null ? queryId : (queryCompanyId != null ? queryCompanyId : queryCompanyIdSnake);
        if (targetId == null && body != null) {
            Object idObj = body.get("id");
            if (idObj == null) idObj = body.get("companyId");
            if (idObj == null) idObj = body.get("company_id");
            if (idObj != null) {
                try {
                    targetId = Long.valueOf(idObj.toString().trim());
                } catch (Exception ignored) {}
            }
        }
        return processDelete(targetId);
    }

    private ResponseEntity<?> processDelete(Long id) {
        Map<String, Object> response = new HashMap<>();

        if (id == null) {
            response.put("message", "Company ID is required to delete company (e.g. /delete/1 or ?id=1)");
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        }

        try {
            CompanyResponseDto deletedCompany = companyService.deleteCompany(id);
            response.put("message", "Company deleted successfully by SuperAdmin");
            response.put("status", true);
            response.put("statusCode", 200);
            response.put("deletedCompanyId", id);
            response.put("data", deletedCompany);
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            response.put("message", e.getMessage());
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred while deleting company");
            response.put("status", false);
            response.put("statusCode", 400);
            return ResponseEntity.status(400).body(response);
        }
    }
}
