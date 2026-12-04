package com.example.esd.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.InMemoryOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.IdTokenClaimNames;

/**
 * "Sign in with Microsoft" (Azure AD / Entra ID). Switches itself on when MS_CLIENT_ID is set; nothing else to configure.
 * Endpoints are written out instead of discovered, so startup needs no network call to Microsoft.
 */
@Configuration
@ConditionalOnExpression("!'${app.microsoft.client-id:}'.isBlank()")
public class MicrosoftOAuthConfig {

    @Bean
    ClientRegistrationRepository clientRegistrationRepository(AppProperties props) {
        AppProperties.Microsoft ms = props.microsoft();
        String tenant = ms.tenantId() == null || ms.tenantId().isBlank() ? "organizations" : ms.tenantId().trim();
        String base = "https://login.microsoftonline.com/" + tenant;
        ClientRegistration.Builder b = ClientRegistration.withRegistrationId("microsoft")
                .clientName("Microsoft")
                .clientId(ms.clientId().trim())
                .clientSecret(ms.clientSecret() == null ? null : ms.clientSecret().trim())
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope("openid", "profile", "email")
                .authorizationUri(base + "/oauth2/v2.0/authorize")
                .tokenUri(base + "/oauth2/v2.0/token")
                .jwkSetUri(base + "/discovery/v2.0/keys")
                .userInfoUri("https://graph.microsoft.com/oidc/userinfo")
                .userNameAttributeName(IdTokenClaimNames.SUB);
        // With a real tenant id the token issuer is fixed, so check it. Multi-tenant values ("organizations",
        // "common") issue tokens from each user's own tenant; the college email-domain check guards those.
        if (!tenant.equals("organizations") && !tenant.equals("common")) b.issuerUri(base + "/v2.0");
        return new InMemoryClientRegistrationRepository(b.build());
    }

    @Bean
    OAuth2AuthorizedClientService authorizedClientService(ClientRegistrationRepository registrations) {
        return new InMemoryOAuth2AuthorizedClientService(registrations);
    }
}
