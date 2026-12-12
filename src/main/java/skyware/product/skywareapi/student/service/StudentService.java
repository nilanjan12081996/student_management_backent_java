package skyware.product.skywareapi.student.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import skyware.product.config.AuthLoginHelper;
import skyware.product.config.JwtUtil;
import skyware.product.error.ValidationError;
import skyware.product.skywareapi.student.dto.StudentLoginResponseDto;
import skyware.product.skywareapi.student.dto.StudentRegisterRequestDto;
import skyware.product.skywareapi.student.dto.StudentRequestDto;
import skyware.product.skywareapi.student.dto.StudentResponseDto;
import skyware.product.skywareapi.student.dto.StudentUpdateRequestDto;
import skyware.product.skywareapi.student.dto.StudentVerifyOtpRequestDto;
import skyware.product.skywareapi.student.entity.StudentEntity;
import skyware.product.skywareapi.student.repository.StudentRepository;
import skyware.product.skywareapi.superadmin.dto.LoginPayloadDto;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentService {

    private final StudentRepository studentRepository;
    private final StudentEmailService studentEmailService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthLoginHelper authLoginHelper;
    private final SecureRandom random = new SecureRandom();

    /**
     * Authenticate a student account via email and password.
     * Requires is_active == 1.
     */
    public StudentLoginResponseDto login(LoginPayloadDto loginPayloadDto) {
        String email = loginPayloadDto.getEmail().trim();
        StudentEntity student = studentRepository.findByEmail(email)
                .orElseThrow(() -> new ValidationError("email not found"));

        authLoginHelper.verifyPasswordAndAccountCondition(
                loginPayloadDto.getPassword(),
                student.getPassword(),
                student.getIsActive() != null && student.getIsActive() == 1,
                "Password is not set for this student",
                "Student account is not active"
        );

        String jwtToken = jwtUtil.generateToken(student.getEmail(), "STUDENT", student.getId());
        return StudentLoginResponseDto.builder()
                .token(jwtToken)
                .role("STUDENT")
                .student(toDto(student))
                .build();
    }

    /**
     * Self-registration by student.
     * Generates OTP, sends verification email, sets added_by_superadmin = 0.
     */
    @Transactional
    public StudentResponseDto registerStudent(StudentRegisterRequestDto dto) {
        if (dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw new ValidationError("Password is required");
        }
        String encodedPassword = passwordEncoder.encode(dto.getPassword());
        String email = dto.getEmail().trim();

        // Check if email already exists
        Optional<StudentEntity> existingOpt = studentRepository.findByEmail(email);
        if (existingOpt.isPresent()) {
            StudentEntity existing = existingOpt.get();
            if (existing.getOtpVerified() != null && existing.getOtpVerified() == 1) {
                throw new ValidationError("Student with this email is already registered and verified");
            }

            // If mobile belongs to another student
            if (dto.getMobile() != null && !dto.getMobile().trim().isEmpty()) {
                Optional<StudentEntity> phoneOpt = studentRepository.findByMobile(dto.getMobile().trim());
                if (phoneOpt.isPresent() && !phoneOpt.get().getId().equals(existing.getId())) {
                    throw new ValidationError("Mobile number is already registered with another student");
                }
            }

            // Unverified student re-registering: generate fresh OTP and update details
            int otp = 100000 + random.nextInt(900000);
            existing.setFullName(dto.getFullName() != null ? dto.getFullName().trim() : existing.getFullName());
            existing.setPassword(encodedPassword);
            existing.setMobile(dto.getMobile() != null ? dto.getMobile().trim() : existing.getMobile());
            existing.setOtp(otp);
            existing.setOtpExpire(LocalDateTime.now().plusMinutes(10));
            existing.setOtpVerified(0);
            existing.setIsVerified(0);
            existing.setIsActive(0);
            existing.setAddedBySuperadmin(0); // Explicitly 0 for self-registration

            StudentEntity saved = studentRepository.save(existing);
            studentEmailService.sendOtpEmail(saved.getEmail(), saved.getFullName(), otp);
            log.info("Student [{}] unverified registration updated, new OTP sent.", saved.getEmail());

            return mapToDto(saved);
        }

        // Check mobile uniqueness if provided
        if (dto.getMobile() != null && !dto.getMobile().trim().isEmpty()) {
            if (studentRepository.findByMobile(dto.getMobile().trim()).isPresent()) {
                throw new ValidationError("Student with this mobile number already exists");
            }
        }

        // Generate 6-digit OTP
        int otp = 100000 + random.nextInt(900000);

        StudentEntity student = StudentEntity.builder()
                .fullName(dto.getFullName() != null ? dto.getFullName().trim() : null)
                .email(email)
                .password(encodedPassword)
                .mobile(dto.getMobile() != null ? dto.getMobile().trim() : null)
                .otp(otp)
                .otpExpire(LocalDateTime.now().plusMinutes(10))
                .otpVerified(0)
                .isVerified(0)
                .isActive(0)
                .addedBySuperadmin(0) // Self registration is ALWAYS 0
                .build();

        StudentEntity saved = studentRepository.save(student);

        // Send OTP email
        studentEmailService.sendOtpEmail(saved.getEmail(), saved.getFullName(), otp);
        log.info("Student [{}] registered successfully, OTP sent. added_by_superadmin = 0", saved.getEmail());

        return mapToDto(saved);
    }

    /**
     * Verify OTP for student registration.
     */
    @Transactional
    public StudentResponseDto verifyOtp(StudentVerifyOtpRequestDto dto) {
        String email = dto.getEmail().trim();
        StudentEntity student = studentRepository.findByEmail(email)
                .orElseThrow(() -> new ValidationError("Student not found with email: " + email));

        if (student.getOtpVerified() != null && student.getOtpVerified() == 1) {
            throw new ValidationError("Student account is already verified");
        }

        if (student.getOtp() == null) {
            throw new ValidationError("No OTP found. Please register or request an OTP again.");
        }

        if (!student.getOtp().equals(dto.getOtp())) {
            throw new ValidationError("Invalid OTP. Please enter the correct OTP.");
        }

        if (student.getOtpExpire() != null && student.getOtpExpire().isBefore(LocalDateTime.now())) {
            throw new ValidationError("OTP has expired. Please request a new OTP.");
        }

        // Mark verified and active (added_by_superadmin remains unchanged, i.e., 0)
        student.setOtpVerified(1);
        student.setIsVerified(1);
        student.setIsActive(1);
        StudentEntity updated = studentRepository.save(student);

        log.info("Student [{}] verified successfully via OTP. otp_verified=1, is_verified=1, is_active=1", updated.getEmail());
        return mapToDto(updated);
    }

    /**
     * Resend OTP for unverified student.
     */
    @Transactional
    public void resendOtp(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new ValidationError("Email is required to resend OTP");
        }
        StudentEntity student = studentRepository.findByEmail(email.trim())
                .orElseThrow(() -> new ValidationError("Student not found with email: " + email));

        if (student.getOtpVerified() != null && student.getOtpVerified() == 1) {
            throw new ValidationError("Student account is already verified");
        }

        int otp = 100000 + random.nextInt(900000);
        student.setOtp(otp);
        student.setOtpExpire(LocalDateTime.now().plusMinutes(10));
        studentRepository.save(student);

        studentEmailService.sendOtpEmail(student.getEmail(), student.getFullName(), otp);
        log.info("Student [{}] resent OTP successfully.", student.getEmail());
    }

    /**
     * Single API method for SuperAdmin to Add or Update a Student:
     * - If dto.getId() is provided -> Updates the existing student
     * - If dto.getId() is null -> Creates a new student (added_by_superadmin = 1)
     */
    @Transactional
    public StudentResponseDto saveOrUpdateStudent(StudentRequestDto dto) {
        if (dto == null) {
            throw new ValidationError("Request body is required");
        }
        if (dto.getId() != null) {
            return applyUpdate(dto.getId(), dto);
        }
        return createStudent(dto);
    }

    /**
     * Admin/SuperAdmin student creation API.
     */
    @Transactional
    public StudentResponseDto createStudent(StudentRequestDto dto) {
        if (dto.getFullName() == null || dto.getFullName().trim().isEmpty()) {
            throw new ValidationError("Full name is required");
        }
        if (dto.getEmail() == null || dto.getEmail().trim().isEmpty()) {
            throw new ValidationError("Email is required");
        }

        boolean isSuperAdmin = isCurrentUserSuperAdmin();
        int addedBySuperadmin = (isSuperAdmin || (dto.getAddedBySuperadmin() != null && dto.getAddedBySuperadmin() == 1)) ? 1 : 0;

        // Check if email already exists
        if (studentRepository.findByEmail(dto.getEmail().trim()).isPresent()) {
            throw new ValidationError("Student with this email already exists");
        }

        // Check mobile if provided
        if (dto.getMobile() != null && !dto.getMobile().trim().isEmpty()) {
            if (studentRepository.findByMobile(dto.getMobile().trim()).isPresent()) {
                throw new ValidationError("Student with this mobile number already exists");
            }
        }

        int activeVal = (dto.getIsActive() != null) ? dto.getIsActive() : 1;
        int otpVerifiedVal = (dto.getOtpVerified() != null) ? dto.getOtpVerified() : (addedBySuperadmin == 1 ? 1 : 0);
        int isVerifiedVal = (dto.getIsVerified() != null) ? dto.getIsVerified() : (addedBySuperadmin == 1 ? 1 : 0);

        StudentEntity student = StudentEntity.builder()
                .fullName(dto.getFullName().trim())
                .email(dto.getEmail().trim())
                .mobile(dto.getMobile() != null ? dto.getMobile().trim() : null)
                .avatar(dto.getAvatar() != null ? dto.getAvatar().trim() : null)
                .statusId(dto.getStatusId())
                .isActive(activeVal)
                .otpVerified(otpVerifiedVal)
                .isVerified(isVerifiedVal)
                .addedBySuperadmin(addedBySuperadmin)
                .build();

        StudentEntity saved = studentRepository.save(student);
        log.info("Student [{}] created successfully by SuperAdmin. added_by_superadmin = {}", saved.getEmail(), addedBySuperadmin);

        return mapToDto(saved);
    }

    public StudentResponseDto getStudentById(Long id) {
        if (id == null) {
            throw new ValidationError("Student ID is required");
        }
        StudentEntity student = studentRepository.findById(id)
                .orElseThrow(() -> new ValidationError("Student not found with id: " + id));
        return mapToDto(student);
    }

    public List<StudentResponseDto> getAllStudents() {
        return studentRepository.findAll(Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public List<StudentResponseDto> getStudentsByIsActive(Integer isActive) {
        if (isActive == null) {
            return getAllStudents();
        }
        return studentRepository.findByIsActive(isActive, Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

<<<<<<< HEAD
=======
    public long getTotalStudentsCount() {
        return studentRepository.count();
    }

>>>>>>> c664b45742dbbbadad1910a7b9c73d42180d7d0c
    @Transactional
    public StudentResponseDto updateStudent(Long id, StudentUpdateRequestDto dto) {
        if (dto == null) {
            throw new ValidationError("Request body is required for updating student");
        }
        StudentRequestDto converted = StudentRequestDto.builder()
                .id(id)
                .fullName(dto.getFullName())
                .email(dto.getEmail())
                .mobile(dto.getMobile())
                .avatar(dto.getAvatar())
                .statusId(dto.getStatusId())
                .isActive(dto.getIsActive())
                .otpVerified(dto.getOtpVerified())
                .isVerified(dto.getIsVerified())
                .addedBySuperadmin(dto.getAddedBySuperadmin())
                .build();
        return applyUpdate(id, converted);
    }

    private StudentResponseDto applyUpdate(Long id, StudentRequestDto dto) {
        if (id == null) {
            throw new ValidationError("Student ID is required");
        }

        StudentEntity student = studentRepository.findById(id)
                .orElseThrow(() -> new ValidationError("Student not found with id: " + id));

        if (dto.getFullName() != null && !dto.getFullName().trim().isEmpty()) {
            student.setFullName(dto.getFullName().trim());
        }

        if (dto.getEmail() != null && !dto.getEmail().trim().isEmpty()) {
            String newEmail = dto.getEmail().trim();
            if (!newEmail.equalsIgnoreCase(student.getEmail())) {
                Optional<StudentEntity> existing = studentRepository.findByEmail(newEmail);
                if (existing.isPresent() && !existing.get().getId().equals(id)) {
                    throw new ValidationError("Email is already registered with another student");
                }
                student.setEmail(newEmail);
            }
        }

        if (dto.getMobile() != null && !dto.getMobile().trim().isEmpty()) {
            String newMobile = dto.getMobile().trim();
            if (!newMobile.equals(student.getMobile())) {
                Optional<StudentEntity> existing = studentRepository.findByMobile(newMobile);
                if (existing.isPresent() && !existing.get().getId().equals(id)) {
                    throw new ValidationError("Mobile number is already registered with another student");
                }
                student.setMobile(newMobile);
            }
        }

        if (dto.getAvatar() != null) {
            student.setAvatar(dto.getAvatar().trim());
        }

        if (dto.getStatusId() != null) {
            student.setStatusId(dto.getStatusId());
        }

        if (dto.getIsActive() != null) {
            student.setIsActive(dto.getIsActive());
        }

        if (dto.getOtpVerified() != null) {
            student.setOtpVerified(dto.getOtpVerified());
        }

        if (dto.getIsVerified() != null) {
            student.setIsVerified(dto.getIsVerified());
        }

        if (dto.getAddedBySuperadmin() != null) {
            student.setAddedBySuperadmin(dto.getAddedBySuperadmin());
        }

        StudentEntity updated = studentRepository.save(student);
        log.info("Student ID [{}] updated successfully.", id);
        return mapToDto(updated);
    }

    @Transactional
    public StudentResponseDto deleteStudent(Long id) {
        if (id == null) {
            throw new ValidationError("Student ID is required");
        }

        StudentEntity student = studentRepository.findById(id)
                .orElseThrow(() -> new ValidationError("Student not found with id: " + id));

        studentRepository.delete(student);
        log.info("Student ID [{}] deleted successfully.", id);

        return mapToDto(student);
    }

    private StudentResponseDto mapToDto(StudentEntity entity) {
<<<<<<< HEAD
        return toDto(entity);
    }

    public static StudentResponseDto toDto(StudentEntity entity) {
=======
>>>>>>> c664b45742dbbbadad1910a7b9c73d42180d7d0c
        String addedByValue = (entity.getAddedBySuperadmin() != null && entity.getAddedBySuperadmin() == 1)
                ? "superadmin"
                : entity.getFullName();

        return StudentResponseDto.builder()
                .id(entity.getId())
                .fullName(entity.getFullName())
                .email(entity.getEmail())
                .mobile(entity.getMobile())
                .avatar(entity.getAvatar())
                .otp(entity.getOtp())
                .otpExpire(entity.getOtpExpire())
                .oAuth(entity.getOAuth())
                .oauthProvider(entity.getOauthProvider())
                .statusId(entity.getStatusId())
                .isActive(entity.getIsActive())
                .otpVerified(entity.getOtpVerified())
                .isVerified(entity.getIsVerified())
                .addedBySuperadmin(addedByValue)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .updatedBy(entity.getUpdatedBy())
                .build();
    }

    private boolean isCurrentUserSuperAdmin() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                return false;
            }
            return auth.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_SUPERADMIN".equals(a.getAuthority()) || "SUPERADMIN".equals(a.getAuthority()));
        } catch (Exception e) {
            return false;
        }
    }
}
