package com.yumyum.backend.meal.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.dto.MealPhotoListResponse;
import com.yumyum.backend.meal.dto.MealPhotoResponse;
import com.yumyum.backend.meal.mapper.MealEntryMapper;
import com.yumyum.backend.meal.query.MealPhotoListQuery;
import com.yumyum.backend.meal.support.MealPhotoCursor;
import com.yumyum.backend.meal.support.MealPhotoCursorCodec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MyPhotoService {

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 100;

    private final MealEntryMapper mealEntryMapper;
    private final PhotoStorage photoStorage;
    private final MealPhotoCursorCodec mealPhotoCursorCodec;

    // 로그인 사용자의 분석완료(done)·사진 있는 끼니를 최신순(eaten_at DESC)으로 페이지네이션 조회한다.
    public MealPhotoListResponse getMyPhotos(
            Long userId,
            String encodedCursor,
            Integer requestedLimit) {

        int limit = validateLimit(requestedLimit);
        MealPhotoCursor cursor = mealPhotoCursorCodec.decode(encodedCursor);
        validateCursor(cursor);

        List<MealEntry> entries = new ArrayList<>(
                mealEntryMapper.findPhotosByUser(
                        new MealPhotoListQuery(userId, cursor, limit + 1)));

        boolean hasNext = entries.size() > limit;
        if (hasNext) {
            entries.remove(entries.size() - 1);
        }

        // photo_url(S3 key)을 매 조회 시 presigned URL로 변환한다(TTL 짧음, 캐시 금지).
        List<MealPhotoResponse> items = entries.stream()
                .map(entry -> new MealPhotoResponse(
                        entry, photoStorage.toUrl(entry.getPhotoUrl())))
                .toList();

        String nextCursor = hasNext && !entries.isEmpty()
                ? mealPhotoCursorCodec.encode(createCursor(entries.get(entries.size() - 1)))
                : null;

        return new MealPhotoListResponse(items, nextCursor);
    }

    // 로그인 사용자의 분석완료·사진 있는 끼니 총 개수를 조회한다(마이 요약용).
    public long countMyPhotos(Long userId) {
        return mealEntryMapper.countPhotosByUser(userId);
    }

    private int validateLimit(Integer requestedLimit) {
        int limit = requestedLimit == null ? DEFAULT_LIMIT : requestedLimit;
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return limit;
    }

    // 빈/필드 누락(또는 id 0 이하) 커서는 첫 페이지 반복 조회를 막기 위해 거부한다.
    private void validateCursor(MealPhotoCursor cursor) {
        if (cursor == null) {
            return;
        }
        if (cursor.getEatenAt() == null
                || cursor.getId() == null
                || cursor.getId() <= 0) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    private MealPhotoCursor createCursor(MealEntry entry) {
        MealPhotoCursor cursor = new MealPhotoCursor();
        cursor.setEatenAt(entry.getEatenAt());
        cursor.setId(entry.getId());
        return cursor;
    }
}
