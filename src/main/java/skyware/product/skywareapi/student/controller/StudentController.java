package skyware.product.skywareapi.student.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.*;
import skyware.product.config.AuthLoginHelper;
import skyware.product.error.ValidationError;
import skyware.product.skywareapi.student.dto.StudentRegisterRequestDto;
import skyware.product.skywareapi.student.dto.StudentRequestDto;
import skyware.product.skywareapi.student.dto.StudentResponseDto;
import skyware.product.skywareapi.student.dto.StudentVerifyOtpRequestDto;
import skyware.product.skywareapi.student.service.StudentService;
import skyware.product.skywareapi.superadmin.dto.LoginPayloadDto;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/skyware/api/student")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;
    private final AuthLoginHelper authLoginHelper;

    @PostMapping("/login")
    public ResponseEntity<?> loginStudent(@Valid @RequestBody LoginPayloadDto loginPayloadDto, BindingResult bindingResult) {
        return authLoginHelper.executeLogin(bindingResult, () -> studentService.login(loginPayloadDto));
    }

    /**
     * Self-registration by student.
     * Generates OTP, sends verification email, sets added_by_superadmin = 0.
     */
    @PostMapping("/register")
    public ResponseEntity<?> registerStudent(
            @Valid @RequestBody StudentRegisterRequestDto registerDto,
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
            StudentResponseDto created = studentService.registerStudent(registerDto);
            response.put("message", "Student registered successfully. An OTP has been sent to your email.");
            response.put("status", true);
            response.put("statusCode", 201);
            response.put("data", created);
            return ResponseEntity.status(201).body(response);
        } catch (ValidationError e) {
            response.put("message", e.getMessage());
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred during registration");
            response.put("status", false);
            response.put("statusCode", 400);
            return ResponseEntity.status(400).body(response);
        }
    }

    /**
     * Verify OTP sent to student's email.
     */
    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(
            @Valid @RequestBody StudentVerifyOtpRequestDto verifyOtpDto,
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
            StudentResponseDto verified = studentService.verifyOtp(verifyOtpDto);
            response.put("message", "OTP verified successfully. Student registration completed.");
            response.put("status", true);
            response.put("statusCode", 200);
            response.put("data", verified);
            return ResponseEntity.status(200).body(response);
        } catch (ValidationError e) {
            response.put("message", e.getMessage());
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred during OTP verification");
            response.put("status", false);
            response.put("statusCode", 400);
            return ResponseEntity.status(400).body(response);
        }
    }

    /**
     * Resend OTP for unverified student.
     */
    @PostMapping("/resend-otp")
    public ResponseEntity<?> resendOtp(@RequestBody Map<String, String> body) {
        Map<String, Object> response = new HashMap<>();
        String email = body != null ? body.get("email") : null;

        if (email == null || email.trim().isEmpty()) {
            response.put("message", "Email is required");
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        }

        try {
            studentService.resendOtp(email);
            response.put("message", "A new OTP has been sent to your email.");
            response.put("status", true);
            response.put("statusCode", 200);
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            response.put("message", e.getMessage());
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred while resending OTP");
            response.put("status", false);
            response.put("statusCode", 400);
            return ResponseEntity.status(400).body(response);
        }
    }

    /**
     * Single API for SuperAdmin to Add or Update a Student:
     * - If 'id' is provided in request body / path / query param -> Updates existing student
     * - If 'id' is omitted / null -> Adds a new student (added_by_superadmin = 1)
     */
    @RequestMapping(
            value = {"", "/save", "/create-or-update", "/add-or-update", "/add", "/create", "/update", "/update/{id}", "/{id}/update", "/edit/{id}"},
            method = {RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH}
    )
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> saveOrUpdateStudent(
            @PathVariable(value = "id", required = false) Long pathId,
            @RequestParam(value = "id", required = false) Long queryId,
            @RequestParam(value = "studentId", required = false) Long queryStudentId,
            @Valid @RequestBody(required = false) StudentRequestDto requestDto,
            BindingResult bindingResult) {
        Map<String, Object> response = new HashMap<>();

        if (requestDto == null) {
            response.put("message", "Request body is required");
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        }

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

        if (requestDto.getId() == null) {
            if (pathId != null) {
                requestDto.setId(pathId);
            } else if (queryId != null) {
                requestDto.setId(queryId);
            } else if (queryStudentId != null) {
                requestDto.setId(queryStudentId);
            }
        }

        try {
            boolean isUpdate = requestDto.getId() != null;
            if (!isUpdate) {
                requestDto.setAddedBySuperadmin(1);
            }

            StudentResponseDto savedStudent = studentService.saveOrUpdateStudent(requestDto);
            String message = isUpdate
                    ? "Student updated successfully by SuperAdmin"
                    : "Student added successfully by SuperAdmin (added_by_superadmin = 1)";
            int statusCode = isUpdate ? 200 : 201;

            response.put("message", message);
            response.put("status", true);
            response.put("statusCode", statusCode);
            response.put("data", savedStudent);
            return ResponseEntity.status(statusCode).body(response);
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
    public ResponseEntity<?> getAllStudents(
            @RequestParam(value = "is_active", required = false) Integer isActiveSnake,
            @RequestParam(value = "isActive", required = false) Integer isActiveCamel) {
        Integer targetIsActive = isActiveSnake != null ? isActiveSnake : isActiveCamel;
        try {
            List<StudentResponseDto> students = (targetIsActive != null)
                    ? studentService.getStudentsByIsActive(targetIsActive)
                    : studentService.getAllStudents();
            String message = (targetIsActive != null)
                    ? "Students with is_active = " + targetIsActive + " fetched successfully"
                    : "Student list fetched successfully";
            return buildStudentListResponse(students, message);
<<<<<<< HEAD
        } catch (Exception e) {
            return buildStudentListError(e, "An unexpected error occurred while fetching students");
        }
    }

    @GetMapping({"/active", "/active-list"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getActiveStudents() {
        try {
            List<StudentResponseDto> students = studentService.getStudentsByIsActive(1);
            return buildStudentListResponse(students, "Active student list (is_active = 1) fetched successfully");
        } catch (Exception e) {
            return buildStudentListError(e, "An unexpected error occurred while fetching active students");
        }
    }

    @GetMapping({"/inactive", "/inactive-list"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getInactiveStudents() {
        try {
            List<StudentResponseDto> students = studentService.getStudentsByIsActive(0);
            return buildStudentListResponse(students, "Inactive student list (is_active = 0) fetched successfully");
        } catch (Exception e) {
            return buildStudentListError(e, "An unexpected error occurred while fetching inactive students");
        }
    }

=======
        } catch (Exception e) {
            return buildStudentListError(e, "An unexpected error occurred while fetching students");
        }
    }

    @GetMapping({"/active", "/active-list"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getActiveStudents() {
        try {
            List<StudentResponseDto> students = studentService.getStudentsByIsActive(1);
            return buildStudentListResponse(students, "Active student list (is_active = 1) fetched successfully");
        } catch (Exception e) {
            return buildStudentListError(e, "An unexpected error occurred while fetching active students");
        }
    }

    @GetMapping({"/inactive", "/inactive-list"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getInactiveStudents() {
        try {
            List<StudentResponseDto> students = studentService.getStudentsByIsActive(0);
            return buildStudentListResponse(students, "Inactive student list (is_active = 0) fetched successfully");
        } catch (Exception e) {
            return buildStudentListError(e, "An unexpected error occurred while fetching inactive students");
        }
    }

    @GetMapping({"/count", "/total"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getTotalStudentsCount() {
        try {
            long totalStudents = studentService.getTotalStudentsCount();
            Map<String, Object> response = new HashMap<>();
            response.put("statusCode", 200);
            response.put("status", true);
            response.put("message", "Total students count fetched successfully");
            response.put("totalStudents", totalStudents);
            response.put("data", Map.of("totalStudents", totalStudents));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return buildStudentListError(e, "An unexpected error occurred while fetching total students count");
        }
    }

>>>>>>> c664b45742dbbbadad1910a7b9c73d42180d7d0c
    private ResponseEntity<?> buildStudentListResponse(List<StudentResponseDto> students, String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("statusCode", 200);
        response.put("status", true);
        response.put("message", message);
        response.put("totalStudents", students.size());
        response.put("data", students);
        return ResponseEntity.ok(response);
    }

    private ResponseEntity<?> buildStudentListError(Exception e, String fallbackMessage) {
        Map<String, Object> response = new HashMap<>();
        response.put("statusCode", 400);
        response.put("status", false);
        response.put("message", e.getMessage() != null ? e.getMessage() : fallbackMessage);
        return ResponseEntity.status(400).body(response);
    }

    @GetMapping({"/details/{id}", "/get/{id}", "/{id}"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getStudentDetails(@PathVariable("id") Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            StudentResponseDto student = studentService.getStudentById(id);
            response.put("statusCode", 200);
            response.put("status", true);
            response.put("message", "Student details fetched successfully");
            response.put("data", student);
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            response.put("statusCode", 422);
            response.put("status", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("statusCode", 400);
            response.put("status", false);
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred");
            return ResponseEntity.status(400).body(response);
        }
    }

    @GetMapping({"/details", "/get"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> getStudentDetailsByParam(
            @RequestParam(value = "id", required = false) Long queryId,
            @RequestParam(value = "studentId", required = false) Long queryStudentId) {
        Long targetId = queryId != null ? queryId : queryStudentId;
        return getStudentDetails(targetId);
    }

    @RequestMapping(
            value = {"/delete/{id}", "/{id}/delete", "/{id}"},
            method = {RequestMethod.DELETE, RequestMethod.POST}
    )
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> deleteStudentById(@PathVariable("id") Long id) {
        return processDelete(id);
    }

    @RequestMapping(
            value = "/delete",
            method = {RequestMethod.DELETE, RequestMethod.POST}
    )
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> deleteStudentByParam(
            @RequestParam(value = "id", required = false) Long queryId,
            @RequestParam(value = "studentId", required = false) Long queryStudentId,
            @RequestBody(required = false) Map<String, Object> body) {

        Long targetId = queryId != null ? queryId : queryStudentId;
        if (targetId == null && body != null) {
            Object idObj = body.get("id");
            if (idObj == null) idObj = body.get("studentId");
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
            response.put("message", "Student ID is required to delete student (e.g. /delete/1 or ?id=1)");
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        }

        try {
            StudentResponseDto deletedStudent = studentService.deleteStudent(id);
            response.put("message", "Student deleted successfully by SuperAdmin");
            response.put("status", true);
            response.put("statusCode", 200);
            response.put("deletedStudentId", id);
            response.put("data", deletedStudent);
            return ResponseEntity.ok(response);
        } catch (ValidationError e) {
            response.put("message", e.getMessage());
            response.put("status", false);
            response.put("statusCode", 422);
            return ResponseEntity.status(422).body(response);
        } catch (Exception e) {
            response.put("message", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred while deleting student");
            response.put("status", false);
            response.put("statusCode", 400);
            return ResponseEntity.status(400).body(response);
        }
    }
}
