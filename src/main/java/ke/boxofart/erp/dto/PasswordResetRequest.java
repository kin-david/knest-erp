package ke.boxofart.erp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class PasswordResetRequest {

    @NotNull(message = "Department ID is required")
    private Long departmentId;

    @NotBlank(message = "New password cannot be blank")
    @Size(min = 8, message = "Password must be at least 8 characters long")
    private String newPassword;

    @NotBlank(message = "Please confirm the new password")
    private String confirmPassword;

    private String notes;

    public PasswordResetRequest() {
    }

    public PasswordResetRequest(Long departmentId, String newPassword, String confirmPassword, String notes) {
        this.departmentId = departmentId;
        this.newPassword = newPassword;
        this.confirmPassword = confirmPassword;
        this.notes = notes;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}

