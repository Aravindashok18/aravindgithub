package com.aravind.ledger.dto;

import com.aravind.ledger.entity.AccountStatus;
import jakarta.validation.constraints.NotBlank;

public class UpdateAccountRequest {

    @NotBlank
    private String ownerName;

    private AccountStatus status;

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public void setStatus(AccountStatus status) {
        this.status = status;
    }
}
