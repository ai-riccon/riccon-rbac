package com.riccon.rbac.auth.infra;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Set;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.context.AuthorizationServerContext;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.settings.OAuth2TokenFormat;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.security.oauth2.server.authorization.token.DefaultOAuth2TokenContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2AccessTokenGenerator;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenGenerator;
import org.springframework.stereotype.Component;

import com.riccon.rbac.auth.domain.TokenGenerator;

/**
 * 实现 Spring Authorization Server 7.2.1 的 OAuth2TokenGenerator 扩展点，委托其不透明令牌生成器
 * 生成高熵随机会话令牌，不启用任何默认 OAuth2/OIDC 端点且不持久化令牌。
 */
@Component
public class SpringAuthorizationServerTokenGenerator
        implements TokenGenerator, OAuth2TokenGenerator<OAuth2AccessToken> {

    private static final String INTERNAL_CLIENT_ID = "riccon-rbac-internal-token";
    private static final String INTERNAL_ISSUER = "riccon-rbac-internal";
    private static final Duration INTERNAL_TOKEN_TTL = Duration.ofHours(24);

    private final OAuth2AccessTokenGenerator delegate;
    private final OAuth2TokenContext internalTokenContext;

    public SpringAuthorizationServerTokenGenerator(Clock clock) {
        this.delegate = new OAuth2AccessTokenGenerator();
        this.delegate.setClock(clock);
        this.internalTokenContext = buildTokenContext();
    }

    @Override
    public String generate() {
        OAuth2AccessToken accessToken = generate(internalTokenContext);
        if (accessToken == null || accessToken.getTokenValue() == null || accessToken.getTokenValue().isBlank()) {
            throw new IllegalStateException("Spring Authorization Server 未生成不透明会话令牌");
        }
        return accessToken.getTokenValue();
    }

    @Override
    public OAuth2AccessToken generate(OAuth2TokenContext context) {
        OAuth2TokenContext effectiveContext = context == null ? internalTokenContext : context;
        return delegate.generate(effectiveContext);
    }

    private OAuth2TokenContext buildTokenContext() {
        RegisteredClient registeredClient = RegisteredClient.withId(INTERNAL_CLIENT_ID)
                .clientId(INTERNAL_CLIENT_ID)
                .clientName(INTERNAL_CLIENT_ID)
                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                .authorizationGrantType(new AuthorizationGrantType("riccon_internal_login"))
                .tokenSettings(TokenSettings.builder()
                        .accessTokenFormat(OAuth2TokenFormat.REFERENCE)
                        .accessTokenTimeToLive(INTERNAL_TOKEN_TTL)
                        .build())
                .build();
        AuthorizationServerSettings serverSettings = AuthorizationServerSettings.builder()
                .issuer(INTERNAL_ISSUER)
                .build();
        AuthorizationServerContext serverContext = new AuthorizationServerContext() {
            @Override
            public String getIssuer() {
                return INTERNAL_ISSUER;
            }

            @Override
            public AuthorizationServerSettings getAuthorizationServerSettings() {
                return serverSettings;
            }
        };
        return DefaultOAuth2TokenContext.builder()
                .registeredClient(registeredClient)
                .principal(new UsernamePasswordAuthenticationToken("riccon-rbac", "n/a", List.of()))
                .authorizationServerContext(serverContext)
                .authorizedScopes(Set.of())
                .tokenType(OAuth2TokenType.ACCESS_TOKEN)
                .authorizationGrantType(new AuthorizationGrantType("riccon_internal_login"))
                .build();
    }
}
