package ke.boxofart.erp.dto;

import jakarta.validation.constraints.NotBlank;

public class DepartmentLoginRequest {

    @NotBlank(message = "Department name is required")
    private String departmentName;

    @NotBlank(message = "Password is required")
    private String password;

    public DepartmentLoginRequest() {
    }

    public DepartmentLoginRequest(String departmentName, String password) {
        this.departmentName = departmentName;
        this.password = password;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}

