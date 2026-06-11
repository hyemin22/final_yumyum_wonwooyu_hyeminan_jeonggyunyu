package com.yumyum.backend.recipe.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recipe.dto.TagCountResponse;
import com.yumyum.backend.recipe.dto.TagListResponse;
import com.yumyum.backend.recipe.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TagService {

    private static final int DEFAULT_LIMIT = 8;
    private static final int MAX_LIMIT = 15;

    private final TagMapper tagMapper;

    // 전체 공개 레시피를 기준으로 인기 태그를 조회한다
    public TagListResponse getPopularTags(Integer requestedLimit) {
        int limit = validateLimit(requestedLimit);

        List<TagCountResponse> items = tagMapper.findPopularTags(limit).stream()
                .map(TagCountResponse::new)
                .toList();

        return new TagListResponse(items);
    }

    // 인기 태그 조회 개수가 1개 이상 15개 이하인지 검증한다
    private int validateLimit(Integer requestedLimit) {
        int limit = requestedLimit == null ? DEFAULT_LIMIT : requestedLimit;
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return limit;
    }
}
