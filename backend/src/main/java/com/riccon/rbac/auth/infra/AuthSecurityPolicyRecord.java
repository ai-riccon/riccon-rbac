package com.riccon.rbac.auth.infra;

/**
 * auth_security_policy 表持久化记录。
 */
public class AuthSecurityPolicyRecord {

    private String policyKey;
    private Integer policyValue;
    private Integer version;

    public String getPolicyKey() {
        return policyKey;
    }

    public void setPolicyKey(String policyKey) {
        this.policyKey = policyKey;
    }

    public Integer getPolicyValue() {
        return policyValue;
    }

    public void setPolicyValue(Integer policyValue) {
        this.policyValue = policyValue;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}
