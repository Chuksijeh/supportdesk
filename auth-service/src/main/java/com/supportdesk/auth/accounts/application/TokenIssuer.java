package com.supportdesk.auth.accounts.application;

import com.supportdesk.auth.accounts.domain.UserAccount;

/** Port: the application layer needs tokens, but does not care how they are made. */
public interface TokenIssuer {

    IssuedToken issue(UserAccount account);
}