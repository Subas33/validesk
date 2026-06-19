package com.validesk.attendance.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "validesk")
public class AppProperties {
    private String jwtSecret;
    private String managerSignupCode;
    private String uploadDir;

    public String getJwtSecret() {
        return jwtSecret;
    }

    public void setJwtSecret(String jwtSecret) {
        this.jwtSecret = jwtSecret;
    }

    public String getManagerSignupCode() {
        return managerSignupCode;
    }

    public void setManagerSignupCode(String managerSignupCode) {
        this.managerSignupCode = managerSignupCode;
    }

    public String getUploadDir() {
        return uploadDir;
    }

    public void setUploadDir(String uploadDir) {
        this.uploadDir = uploadDir;
    }
}
