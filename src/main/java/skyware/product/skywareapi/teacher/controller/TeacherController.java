package skyware.product.skywareapi.teacher.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.*;
import skyware.product.config.AuthLoginHelper;
import skyware.product.error.ValidationError;
import skyware.product.skywareapi.superadmin.dto.LoginPayloadDto;
import skyware.product.skywareapi.teacher.dto.TeacherRegisterRequestDto;
import skyware.product.skywareapi.teacher.dto.TeacherResponseDto;
import skyware.product.skywareapi.teacher.dto.TeacherUpdateRequestDto;
import skyware.product.skywareapi.teacher.dto.TeacherCompanyMapRequestDto;
import skyware.product.skywareapi.teacher.dto.TeacherCompanyMapResponseDto;
import skyware.product.skywareapi.teacher.dto.TeacherSpecialisationMapRequestDto;
import skyware.product.skywareapi.teacher.dto.TeacherSpecialisationResponseDto;
import skyware.product.skywareapi.teacher.dto.TeacherVerifyOtpRequestDto;
import skyware.product.skywareapi.teacher.service.TeacherCompanyMapService;
import skyware.product.skywareapi.teacher.service.TeacherSpecialisationMapService;
import skyware.product.skywareapi.teacher.service.TeacherService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/skyware/api/teacher")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;
    private final TeacherSpecialisationMapService teacherSpecialisationMapService;
    private final TeacherCompanyMapService teacherCompanyMapService;
    private final AuthLoginHelper authLoginHelper;

    @PostMapping("/login")
    public ResponseEntity<?> loginTeacher(@Valid @RequestBody LoginPayloadDto loginPayloadDto, BindingResult bindingResult) {
        return authLoginHelper.executeLogin(bindingResult, () -> teacherService.login(loginPayloadDto));
    }

    @PostMapping("/register")
    public ResponseEntity<?> registerTeacher(@Valid @RequestBody TeacherRegisterRequestDto registerDto, BindingResult bindingResult) {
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
            TeacherResponseDto teacherResponseDto = teacherService.register(registerDto);
            response.put("message", "Teacher registered successfully. An OTP has been sent to your email.");
            response.put("status", true);
            response.put("statusCode", 201);
            response.put("data", teacherResponseDto);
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

    @PostMapping({"/add", "/create", "/save"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> addTeacherBySuperAdmin(
            @Valid @RequestBody TeacherRegisterRequestDto registerDto,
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
            TeacherResponseDto teacherResponseDto = teacherService.createTeacherBySuperAdmin(registerDto);
            response.put("message", "Teacher added successfully by SuperAdmin (created_by_superadmin = 1)");
            response.put("status", true);
            response.put("statusCode", 201);
            response.put("data", teacherResponseDto);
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
    public ResponseEntity<?> verifyOtp(@Valid @RequestBody TeacherVerifyOtpRequestDto verifyOtpDto, BindingResult bindingResult) {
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
            TeacherResponseDto teacherResponseDto = teacherService.verifyOtp(verifyOtpDto);
            response.put("message", "OTP verified successfully. Teacher verification completed.");
            response.put("status", true);
            response.put("statusCode", 200);
            response.put("data", teacherResponseDto);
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

    @GetMapping({"", "/list", "/all"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getAllTeachers(
            @RequestParam(value = "status", required = false) Integer status) {
        try {
            List<TeacherResponseDto> teachers = (status != null)
                    ? teacherService.getTeachersByStatus(status)
                    : teacherService.getAllTeachers();
            String message = (status != null)
                    ? "Teachers with status = " + status + " fetched successfully"
                    : "Teacher list fetched successfully";
            return buildTeacherListResponse(teachers, message);
<<<<<<< HEAD
        } catch (Exception e) {
            return buildTeacherListError(e, "An unexpected error occurred while fetching teacher list");
        }
    }

    @GetMapping({"/active", "/active-list"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getActiveTeachers() {
        try {
            List<TeacherResponseDto> teachers = teacherService.getTeachersByStatus(1);
            return buildTeacherListResponse(teachers, "Active teacher list (status = 1) fetched successfully");
        } catch (Exception e) {
            return buildTeacherListError(e, "An unexpected error occurred while fetching active teacher list");
        }
    }

    @GetMapping({"/inactive", "/inactive-list"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getInactiveTeachers() {
        try {
            List<TeacherResponseDto> teachers = teacherService.getTeachersByStatus(0);
            return buildTeacherListResponse(teachers, "Inactive teacher list (status = 0) fetched successfully");
        } catch (Exception e) {
            return buildTeacherListError(e, "An unexpected error occurred while fetching inactive teacher list");
        }
    }

=======
        } catch (Exception e) {
            return buildTeacherListError(e, "An unexpected error occurred while fetching teacher list");
        }
    }

    @GetMapping({"/active", "/active-list"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getActiveTeachers() {
        try {
            List<TeacherResponseDto> teachers = teacherService.getTeachersByStatus(1);
            return buildTeacherListResponse(teachers, "Active teacher list (status = 1) fetched successfully");
        } catch (Exception e) {
            return buildTeacherListError(e, "An unexpected error occurred while fetching active teacher list");
        }
    }

    @GetMapping({"/inactive", "/inactive-list"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getInactiveTeachers() {
        try {
            List<TeacherResponseDto> teachers = teacherService.getTeachersByStatus(0);
            return buildTeacherListResponse(teachers, "Inactive teacher list (status = 0) fetched successfully");
        } catch (Exception e) {
            return buildTeacherListError(e, "An unexpected error occurred while fetching inactive teacher list");
        }
    }

    @GetMapping({"/count", "/total"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getTotalTeachersCount() {
        try {
            long totalTeachers = teacherService.getTotalTeachersCount();
            Map<String, Object> response = new HashMap<>();
            response.put("statusCode", 200);
            response.put("status", true);
            response.put("message", "Total teachers count fetched successfully");
            response.put("totalTeachers", totalTeachers);
            response.put("data", Map.of("totalTeachers", totalTeachers));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return buildTeacherListError(e, "An unexpected error occurred while fetching total teachers count");
        }
    }

>>>>>>> c664b45742dbbbadad1910a7b9c73d42180d7d0c
    private ResponseEntity<?> buildTeacherListResponse(List<TeacherResponseDto> teachers, String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("statusCode", 200);
        response.put("status", true);
        response.put("message", message);
        response.put("totalTeachers", teachers.size());
        response.put("data", teachers);
        return ResponseEntity.ok(response);
    }

    private ResponseEntity<?> buildTeacherListError(Exception e, String fallbackMessage) {
        Map<String, Object> response = new HashMap<>();
        response.put("statusCode", 400);
        response.put("status", false);
        response.put("message", e.getMessage() != null ? e.getMessage() : fallbackMessage);
        return ResponseEntity.status(400).body(response);
    }

    @PatchMapping(value = {"/toggle-status/{id}", "/status/{id}", "/{id}/toggle-status"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> toggleTeacherStatus(@PathVariable("id") Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            TeacherResponseDto updatedTeacher = teacherService.toggleTeacherStatus(id);
            response.put("statusCode", 200);
            response.put("status", true);
            response.put("message", "Teacher status toggled successfully to " + updatedTeacher.getStatus());
            response.put("currentStatus", updatedTeacher.getStatus());
            response.put("data", updatedTeacher);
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
    public ResponseEntity<?> toggleTeacherStatusByParam(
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
            response.put("message", "Teacher id parameter is required (e.g. ?id=1)");
            return ResponseEntity.status(422).body(response);
        }
        try {
            TeacherResponseDto updatedTeacher = teacherService.toggleTeacherStatus(targetId);
            response.put("statusCode", 200);
            response.put("status", true);
            response.put("message", "Teacher status toggled successfully to " + updatedTeacher.getStatus());
            response.put("currentStatus", updatedTeacher.getStatus());
            response.put("data", updatedTeacher);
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

    @GetMapping({"/details/{id}", "/get/{id}", "/{id}"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getTeacherDetails(@PathVariable("id") Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            TeacherResponseDto teacher = teacherService.getTeacherById(id);
            response.put("statusCode", 200);
            response.put("status", true);
            response.put("message", "Teacher details fetched successfully");
            response.put("data", teacher);
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            response.put("statusCode", 422);
            response.put("status", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("statusCode", 400);
            response.put("status", false);
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred while fetching teacher");
            return ResponseEntity.status(400).body(response);
        }
    }

    @RequestMapping(
            value = {"/update/{id}", "/{id}/update", "/edit/{id}"},
            method = {RequestMethod.PUT, RequestMethod.POST, RequestMethod.PATCH}
    )
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> updateTeacherById(
            @PathVariable("id") Long id,
            @RequestBody(required = false) TeacherUpdateRequestDto updateDto) {
        return processUpdate(id, updateDto);
    }

    @RequestMapping(
            value = "/update",
            method = {RequestMethod.PUT, RequestMethod.POST, RequestMethod.PATCH}
    )
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> updateTeacherByParam(
            @RequestParam(value = "id", required = false) Long queryId,
            @RequestParam(value = "teacherId", required = false) Long queryTeacherId,
            @RequestBody(required = false) TeacherUpdateRequestDto updateDto) {

        Long targetId = queryId != null ? queryId : queryTeacherId;
        if (targetId == null && updateDto != null && updateDto.getId() != null) {
            targetId = updateDto.getId();
        }
        return processUpdate(targetId, updateDto);
    }

    private ResponseEntity<?> processUpdate(Long id, TeacherUpdateRequestDto updateDto) {
        Map<String, Object> response = new HashMap<>();

        if (id == null) {
            response.put("message", "Teacher ID is required to update teacher (e.g. /update/1 or ?id=1)");
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        }

        if (updateDto == null) {
            response.put("message", "Request body is required for updating teacher");
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        }

        try {
            TeacherResponseDto updatedTeacher = teacherService.updateTeacher(id, updateDto);
            response.put("message", "Teacher updated successfully by SuperAdmin");
            response.put("status", true);
            response.put("statusCode", 200);
            response.put("data", updatedTeacher);
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            response.put("message", e.getMessage());
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred while updating teacher");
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
    public ResponseEntity<?> deleteTeacherById(@PathVariable("id") Long id) {
        return processDelete(id);
    }

    @RequestMapping(
            value = "/delete",
            method = {RequestMethod.DELETE, RequestMethod.POST}
    )
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> deleteTeacherByParam(
            @RequestParam(value = "id", required = false) Long queryId,
            @RequestParam(value = "teacherId", required = false) Long queryTeacherId,
            @RequestBody(required = false) Map<String, Object> body) {

        Long targetId = queryId != null ? queryId : queryTeacherId;
        if (targetId == null && body != null) {
            Object idObj = body.get("id");
            if (idObj == null) idObj = body.get("teacherId");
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
            response.put("message", "Teacher ID is required to delete teacher (e.g. /delete/1 or ?id=1)");
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        }

        try {
            TeacherResponseDto deletedTeacher = teacherService.deleteTeacher(id);
            response.put("message", "Teacher deleted successfully by SuperAdmin");
            response.put("status", true);
            response.put("statusCode", 200);
            response.put("deletedTeacherId", id);
            response.put("data", deletedTeacher);
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            response.put("message", e.getMessage());
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred while deleting teacher");
            response.put("status", false);
            response.put("statusCode", 400);
            return ResponseEntity.status(400).body(response);
        }
    }

    @PostMapping({"/map-specialisation", "/map-specialisations"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> mapSpecialisations(
            @Valid @RequestBody TeacherSpecialisationMapRequestDto dto,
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
            TeacherSpecialisationResponseDto result = teacherSpecialisationMapService.mapSpecialisations(dto);
            response.put("statusCode", 201);
            response.put("status", true);
            response.put("message", "Teacher specialisations mapped successfully");
            response.put("data", result);
            return ResponseEntity.status(201).body(response);
        } catch (ValidationError e) {
            response.put("statusCode", 422);
            response.put("status", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("statusCode", 400);
            response.put("status", false);
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred while mapping teacher specialisations");
            return ResponseEntity.status(400).body(response);
        }
    }

    @PostMapping("/map-company")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> mapTeacherToCompany(
            @Valid @RequestBody TeacherCompanyMapRequestDto dto,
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
            TeacherCompanyMapResponseDto result = teacherCompanyMapService.mapTeacherToCompany(dto);
            response.put("statusCode", 201);
            response.put("status", true);
            response.put("message", "Teacher mapped to company successfully with status 1");
            response.put("data", result);
            return ResponseEntity.status(201).body(response);
        } catch (ValidationError e) {
            response.put("statusCode", 422);
            response.put("status", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("statusCode", 400);
            response.put("status", false);
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred while mapping teacher to company");
            return ResponseEntity.status(400).body(response);
        }
    }
}
