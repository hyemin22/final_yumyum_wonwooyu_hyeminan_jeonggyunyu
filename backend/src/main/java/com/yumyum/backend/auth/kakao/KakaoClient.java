package com.yumyum.backend.auth.kakao;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class KakaoClient {

    private final RestClient restClient;
    private final String tokenUrl;
    private final String userInfoUrl;
    private final String clientId;
    private final String clientSecret;

    public KakaoClient(
            @Value("${kakao.token-url}") String tokenUrl,
            @Value("${kakao.user-info-url}") String userInfoUrl,
            @Value("${kakao.client-id}") String clientId,
            @Value("${kakao.client-secret}") String clientSecret) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000); // 3초
        factory.setReadTimeout(5000);    // 5초
        this.restClient = RestClient.builder().requestFactory(factory).build();
        this.tokenUrl = tokenUrl;
        this.userInfoUrl = userInfoUrl;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public KakaoUserInfo getUserInfo(String code, String redirectUri) {
        String accessToken = exchangeCodeForToken(code, redirectUri);
        try {
            KakaoUserInfo userInfo = restClient.get()
                    .uri(userInfoUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(KakaoUserInfo.class);

            if (userInfo == null || userInfo.getId() == null) {
                throw new BusinessException(ErrorCode.INVALID_TOKEN);
            }
            return userInfo;
        } catch (RestClientException e) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
    }

    private String exchangeCodeForToken(String code, String redirectUri) {
        try {
            MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
            params.add("grant_type", "authorization_code");
            params.add("client_id", clientId);
            if (StringUtils.hasText(clientSecret)) params.add("client_secret", clientSecret);
            params.add("redirect_uri", redirectUri);
            params.add("code", code);

            KakaoTokenResponse response = restClient.post()
                    .uri(tokenUrl)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(params)
                    .retrieve()
                    .body(KakaoTokenResponse.class);

            if (response == null || response.getAccessToken() == null) {
                throw new BusinessException(ErrorCode.INVALID_TOKEN);
            }
            return response.getAccessToken();
        } catch (RestClientException e) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
    }
}
