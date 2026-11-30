package com.telemtry.telemetryserver.user.application.pat;

import com.telemtry.telemetryserver.common.exception.ResourceNotFoundException;
import com.telemtry.telemetryserver.common.infrastructure.hash.Hasher;
import com.telemtry.telemetryserver.common.infrastructure.secureKeyGenerator.SecureKeyGenerator;
import com.telemtry.telemetryserver.user.api.CurrentUserProvider;
import com.telemtry.telemetryserver.user.api.request.PersonalAccessTokenRequestDto;
import com.telemtry.telemetryserver.user.api.response.PersonalAccessTokenResponseDto;
import com.telemtry.telemetryserver.user.domain.model.PersonalAccessToken;
import com.telemtry.telemetryserver.user.domain.model.User;
import com.telemtry.telemetryserver.user.infrastructure.repository.pat.JpaPatRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class PersonalAccessTokenService {

    private final JpaPatRepository repository;
    private final CurrentUserProvider currentUserProvider;
    private final Hasher hasher;
    private final SecureKeyGenerator secureKeyGenerator;
    private static final Logger logger = LoggerFactory.getLogger(PersonalAccessTokenService.class);
    private static final String PAT_PREFIX = "pat_";
    /** Default lifetime when the caller does not specify one. */
    private static final long DEFAULT_LIFETIME_DAYS = 90;


    public PersonalAccessTokenService(JpaPatRepository repository,
                                      @Qualifier("userSecurityCurrentUserProvider")
                                      CurrentUserProvider currentUserProvider,
                                      @Qualifier("sha256Hasher")
                                      Hasher hasher,
                                      @Qualifier("secureRandomKeyGenerator")
                                      SecureKeyGenerator secureKeyGenerator) {
        this.repository = repository;
        this.currentUserProvider = currentUserProvider;
        this.hasher = hasher;
        this.secureKeyGenerator = secureKeyGenerator;
    }


    @Transactional
    public String createToken(PersonalAccessTokenRequestDto dto) {

        User user = currentUserProvider.currentUser();

        PersonalAccessToken personalAccessToken = mapToToken(dto);

        personalAccessToken.setOwner(user);

        String patKey = PAT_PREFIX + secureKeyGenerator.generateSecureKey().replace("-", "");
        personalAccessToken.setTokenHash(hasher.getHash(patKey));

        repository.save(personalAccessToken);

        logger.info("PAT created. tokenId={} userId={}", personalAccessToken.getPublicId(), user.getId());

        return patKey;
    }

    public List<PersonalAccessTokenResponseDto> mapToResponseDto(List<PersonalAccessToken> tokenList) {
        return tokenList.stream().map(this::mapToResponseToken).toList();
    }

    public Optional<PersonalAccessToken> findByTokenHashWithOwner(String token) {
        return repository.findByTokenHashWithOwner(hasher.getHash(token));
    }

    /**
     * Null-safe: a token without an expiry never expires, it does not crash authentication.
     */
    public boolean isExpiredOrRevoked(PersonalAccessToken personalAccessToken) {

        if (Boolean.TRUE.equals(personalAccessToken.getRevoked())) {
            return true;
        }

        LocalDateTime expiration = personalAccessToken.getExpirationDateAndTime();

        return expiration != null && expiration.isBefore(LocalDateTime.now());
    }

    private PersonalAccessTokenResponseDto mapToResponseToken(PersonalAccessToken token) {
        return new PersonalAccessTokenResponseDto(
                token.getPublicId(),
                token.getTokenName(),
                token.getCreationDate(),
                token.getExpirationDateAndTime(),
                token.getRevoked()
        );
    }

    private PersonalAccessToken mapToToken(PersonalAccessTokenRequestDto dto) {

        PersonalAccessToken personalAccessToken = new PersonalAccessToken();

        personalAccessToken.setTokenName(dto.getTokenName());
        personalAccessToken.setExpirationDateAndTime(
                dto.getExpirationDate() == null
                        ? LocalDateTime.now().plusDays(DEFAULT_LIFETIME_DAYS)
                        : dto.getExpirationDate()
        );
        personalAccessToken.setRevoked(Boolean.FALSE);

        return personalAccessToken;
    }


    @Transactional
    public void revokePat(String tokenId) {

        User user = currentUserProvider.currentUser();

        PersonalAccessToken token = repository.findByPublicId(tokenId)
                .orElseThrow(() -> new ResourceNotFoundException("PAT token with id " + tokenId + " not found"));

        if (token.getOwner() == null || token.getOwner().getId() != user.getId()) {
            logger.warn("Cross-tenant PAT revoke blocked. userId={} tokenId={}", user.getId(), tokenId);
            throw new ResourceNotFoundException("PAT token with id " + tokenId + " not found");
        }

        token.setRevoked(Boolean.TRUE);
        repository.save(token);

        logger.info("PAT revoked. tokenId={}", tokenId);
    }
}
