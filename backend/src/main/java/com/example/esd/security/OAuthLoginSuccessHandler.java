package com.example.esd.security;

import com.example.esd.config.AppProperties;
import com.example.esd.entity.Account;
import com.example.esd.entity.User;
import com.example.esd.repository.AccountRepository;
import com.example.esd.repository.UserRepository;
import com.example.esd.service.TokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * After Google sign-in: find the 'google' account by Google's subject id, or (first time) link one to the
 * student with the same email; then hand the frontend our access + refresh token in the URL fragment.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuthLoginSuccessHandler implements AuthenticationSuccessHandler {
    private final UserRepository users;
    private final AccountRepository accounts;
    private final TokenService tokens;
    private final AppProperties props;
    private final TransactionTemplate tx;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User principal = (OAuth2User) authentication.getPrincipal();
        String subject = principal.getName();
        String email = principal.getAttribute("email");
        boolean verified = Boolean.TRUE.equals(principal.getAttribute("email_verified"));
        request.getSession().invalidate();

        User user = tx.execute(s -> accounts.findByProviderIdAndAccountId(Account.GOOGLE, subject)
                .map(a -> users.findById(a.getUser().getId()).orElseThrow())
                .orElseGet(() -> {
                    if (email == null || !verified) return null;
                    return users.findByEmailIgnoreCase(email.trim())
                            .map(u -> { accounts.save(Account.google(u, subject)); return u; })
                            .orElse(null);
                }));
        if (user == null) {
            redirect(response, "error=" + enc("No student has the email " + email
                    + ". Sign in with your roll number and password instead."));
            return;
        }
        var pair = tokens.issue(user);
        redirect(response, "accessToken=" + enc(pair.accessToken()) + "&refreshToken=" + enc(pair.refreshToken())
                + "&expiresIn=" + pair.expiresIn());
    }

    public void onFailure(HttpServletRequest request, HttpServletResponse response,
                          AuthenticationException e) throws IOException {
        String detail = e.getMessage();
        if (e instanceof OAuth2AuthenticationException oauth) {
            var err = oauth.getError();
            detail = err.getErrorCode() + (err.getDescription() == null ? "" : ": " + err.getDescription());
        }
        log.warn("Google login failed: {}", detail, e);
        redirect(response, "error=" + enc("Google sign-in failed (" + detail + ")"));
    }

    private void redirect(HttpServletResponse response, String fragment) throws IOException {
        response.sendRedirect(props.frontendUrl() + "/oauth/callback#" + fragment);
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
