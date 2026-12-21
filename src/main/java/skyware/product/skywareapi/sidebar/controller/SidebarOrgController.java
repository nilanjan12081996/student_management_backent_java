package skyware.product.skywareapi.sidebar.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import skyware.product.skywareapi.sidebar.dto.SidebarRequestDto;
import skyware.product.skywareapi.sidebar.entity.SidebarOrgEntity;
import skyware.product.skywareapi.sidebar.service.SidebarOrgService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping({
        "/skyware/api/organaisation/sidebar",
        "/skyware/api/company/sidebar",
        "/skyware/api/sidebar-org"
})
public class SidebarOrgController {

    private final SidebarOrgService sidebarOrgService;

    @PostMapping("/add")
    @PreAuthorize("hasAnyRole('SUPERADMIN', 'ADMIN')")
    public ResponseEntity<?> addOrgSidebar(
            @Valid @RequestBody SidebarRequestDto sidebarRequestDto,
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
            SidebarOrgEntity saved = sidebarOrgService.saveOrgSidebar(sidebarRequestDto);
            response.put("message", "Organisation sidebar added successfully");
            response.put("status", true);
            response.put("statusCode", 201);
            response.put("data", saved);
            return ResponseEntity.status(201).body(response);
        } catch (Exception e) {
            response.put("message", e.getMessage());
            response.put("status", false);
            response.put("statusCode", 400);
            return ResponseEntity.status(400).body(response);
        }
    }

    @GetMapping({"", "/list", "/all"})
    @PreAuthorize("hasAnyRole('COMPANY', 'SUPERADMIN', 'ADMIN')")
    public ResponseEntity<?> listOrgSidebars() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<SidebarOrgEntity> sidebars = sidebarOrgService.getActiveOrgSidebars();
            response.put("message", "Organisation sidebar listed successfully");
            response.put("status", true);
            response.put("statusCode", 200);
            response.put("totalItems", sidebars.size());
            response.put("data", sidebars);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("message", e.getMessage());
            response.put("status", false);
            response.put("statusCode", 400);
            return ResponseEntity.status(400).body(response);
        }
    }
}
