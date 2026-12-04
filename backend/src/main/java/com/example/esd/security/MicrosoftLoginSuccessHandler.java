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
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * After Microsoft sign-in: find the 'microsoft' account by the Azure object id, or link one to the student
 * with the same college email; store the tokens; hand the SPA our access + refresh token in the URL fragment.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MicrosoftLoginSuccessHandler implements AuthenticationSuccessHandler {
    private final UserRepository users;
    private final AccountRepository accounts;
    private final TokenService tokens;
    private final AppProperties props;
    private final TransactionTemplate tx;
    private final ObjectProvider<OAuth2AuthorizedClientService> clients;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User principal = (OAuth2User) authentication.getPrincipal();
        String email = firstNonBlank(principal.getAttribute("email"),
                principal.getAttribute("preferred_username"), principal.getAttribute("upn"));
        String subject = firstNonBlank(principal.getAttribute("oid"), principal.getAttribute("sub"), principal.getName());
        OAuth2AuthorizedClient client = authentication instanceof OAuth2AuthenticationToken t && clients.getIfAvailable() != null
                ? clients.getIfAvailable().loadAuthorizedClient(t.getAuthorizedClientRegistrationId(), t.getName()) : null;
        request.getSession().invalidate();

        if (email == null || !props.isCollegeEmail(email)) {
            redirect(response, "error=" + enc("Use your @" + props.allowedEmailDomain() + " Microsoft account"));
            return;
        }
        User user = tx.execute(s -> {
            Account acc = accounts.findByProviderIdAndAccountId(Account.MICROSOFT, subject).orElse(null);
            if (acc == null) {
                User u = users.findByEmailIgnoreCase(email.trim()).orElse(null);
                if (u == null) return null;
                acc = new Account();
                acc.setUser(u);
                acc.setProviderId(Account.MICROSOFT);
                acc.setAccountId(subject);
            }
            if (client != null) {
                acc.setAccessToken(client.getAccessToken().getTokenValue());
                acc.setAccessTokenExpiresAt(client.getAccessToken().getExpiresAt());
                acc.setScope(String.join(" ", client.getAccessToken().getScopes()));
                if (client.getRefreshToken() != null) {
                    acc.setRefreshToken(client.getRefreshToken().getTokenValue());
                    acc.setRefreshTokenExpiresAt(client.getRefreshToken().getExpiresAt());
                }
            }
            if (principal instanceof OidcUser oidc) acc.setIdToken(oidc.getIdToken().getTokenValue());
            accounts.save(acc);
            User u = users.findById(acc.getUser().getId()).orElseThrow();
            u.setEmailVerified(true);
            return u;
        });
        if (user == null) {
            redirect(response, "error=" + enc("No student is linked to " + email
                    + " yet. Sign in with your roll number and password instead."));
            return;
        }
        var pair = tokens.issue(user);
        redirect(response, "accessToken=" + enc(pair.accessToken()) + "&refreshToken=" + enc(pair.refreshToken())
                + "&expiresIn=" + pair.expiresIn());
    }

    public void onFailure(HttpServletRequest request, HttpServletResponse response,
                          AuthenticationException e) throws IOException {
        log.warn("Microsoft login failed: {}", e.getMessage());
        redirect(response, "error=" + enc("Microsoft sign-in failed"));
    }

    private void redirect(HttpServletResponse response, String fragment) throws IOException {
        response.sendRedirect(props.frontendUrl() + "/oauth/callback#" + fragment);
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static String firstNonBlank(Object... values) {
        for (Object v : values) if (v instanceof String s && !s.isBlank()) return s;
        return null;
    }
}
