package com.yumyum.backend.auth.kakao;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class KakaoClient {

    private final RestClient restClient;
    private final String userInfoUrl;

    public KakaoClient(@Value("${kakao.user-info-url}") String userInfoUrl) {
        this.restClient = RestClient.create();
        this.userInfoUrl = userInfoUrl;
    }

    public KakaoUserInfo getUserInfo(String kakaoAccessToken) {
        try {
            return restClient.get()
                    .uri(userInfoUrl)
                    .header("Authorization", "Bearer " + kakaoAccessToken)
                    .retrieve()
                    .body(KakaoUserInfo.class);
        } catch (RestClientResponseException e) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
    }
}
