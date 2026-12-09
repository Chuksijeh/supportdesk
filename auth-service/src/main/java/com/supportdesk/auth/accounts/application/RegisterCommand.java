package com.supportdesk.auth.accounts.application;

public record RegisterCommand(String email, String password) {

    @Override
    public String toString() {
        return "RegisterCommand[email=" + email + ", password=***]";
    }
}