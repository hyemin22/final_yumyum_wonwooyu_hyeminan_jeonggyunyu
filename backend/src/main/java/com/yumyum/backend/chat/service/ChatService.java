package com.yumyum.backend.chat.service;

import com.yumyum.backend.chat.ai.ChatAnswerer;
import com.yumyum.backend.chat.ai.ChatContext;
import com.yumyum.backend.chat.domain.ChatMessage;
import com.yumyum.backend.chat.domain.ChatSession;
import com.yumyum.backend.chat.dto.ChatMessageListResponse;
import com.yumyum.backend.chat.dto.ChatMessageResponse;
import com.yumyum.backend.chat.dto.ChatSessionResponse;
import com.yumyum.backend.chat.dto.SendMessageRequest;
import com.yumyum.backend.chat.mapper.ChatMessageMapper;
import com.yumyum.backend.chat.mapper.ChatSessionMapper;
import com.yumyum.backend.chat.support.ChatMessageCursor;
import com.yumyum.backend.chat.support.ChatMessageCursorCodec;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recipe.dto.RecipeDetailResponse;
import com.yumyum.backend.recipe.dto.RecipeIngredientResponse;
import com.yumyum.backend.recipe.dto.RecipeStepResponse;
import com.yumyum.backend.recipe.service.RecipeService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChatService {

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 100;
    private static final int MAX_HISTORY = 20;

    private final ChatSessionMapper chatSessionMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final ChatMessageCursorCodec chatMessageCursorCodec;
    private final RecipeService recipeService;
    private final ChatAnswerer chatAnswerer;
    private final ChatSessionFinder chatSessionFinder;
    private final ChatMessageWriter chatMessageWriter;
    private final ChatTurnGuard chatTurnGuard;

    // 사용자-레시피 채팅 세션을 조회하고 없으면 새로 생성한다.
    @Transactional
    public ChatSessionResponse getOrCreateSession(Long userId, Long recipeId) {
        recipeService.getRecipeDetail(recipeId, userId);

        ChatSession session = chatSessionMapper.findByUserAndRecipe(userId, recipeId);
        if (session == null) {
            session = new ChatSession();
            session.setUserId(userId);
            session.setRecipeId(recipeId);
            try {
                chatSessionMapper.insert(session);
            } catch (DataIntegrityViolationException e) {
                // REQUIRES_NEW로 재조회 — 외부 트랜잭션 스냅샷(REPEATABLE READ) 우회
                session = chatSessionFinder.findByUserAndRecipe(userId, recipeId);
                if (session == null) throw new BusinessException(ErrorCode.INTERNAL_ERROR);
            }
        }

        return new ChatSessionResponse(session);
    }

    // 본인 소유 세션의 대화 내역을 오래된 순으로 페이지네이션 조회한다.
    public ChatMessageListResponse getMessages(
            Long userId,
            Long sessionId,
            String encodedCursor,
            Integer requestedLimit) {
        ChatSession session = findOwnedSession(userId, sessionId);
        int limit = validateLimit(requestedLimit);
        ChatMessageCursor cursor = chatMessageCursorCodec.decode(encodedCursor);
        Long cursorMessageId = resolveCursorMessageId(cursor);

        List<ChatMessage> messages = new ArrayList<>(chatMessageMapper.findBySession(
                session.getId(),
                cursorMessageId,
                limit + 1));

        boolean hasNext = messages.size() > limit;
        if (hasNext) {
            messages.remove(messages.size() - 1);
        }
        Collections.reverse(messages);

        List<ChatMessageResponse> items = messages.stream()
                .map(ChatMessageResponse::new)
                .toList();

        String nextCursor = hasNext
                ? chatMessageCursorCodec.encode(createCursor(messages.get(0)))
                : null;

        return new ChatMessageListResponse(items, nextCursor);
    }

    // 사용자 질문으로 AI 응답을 생성하고, 성공하면 질문과 답변을 함께 저장한 뒤 응답 메시지를 반환한다.
    // 느린 GMS 호출이 DB 커넥션을 점유하지 않도록 트랜잭션 밖에서 호출하고(NOT_SUPPORTED),
    // 질문은 AI 호출 전 메모리 컨텍스트에만 추가한다 — 호출이 실패하면 아무것도 저장되지 않아
    // 답변 없는 고아 질문이 남거나 재시도 시 질문이 중복 저장되지 않는다.
    // 같은 세션의 답변 생성을 직렬화한다(처리 중이면 409).
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public ChatMessageResponse sendMessage(
            Long userId,
            Long sessionId,
            SendMessageRequest request) {
        ChatSession session = findOwnedSession(userId, sessionId);
        return chatTurnGuard.runExclusively(
                session.getId(),
                () -> generateAnswer(session, request.getContent()));
    }

    // 한 턴을 처리한다: 질문을 메모리 컨텍스트에 추가 → (트랜잭션 밖) AI 답변 생성 → 성공 시 질문·답변을 함께 저장.
    private ChatMessageResponse generateAnswer(ChatSession session, String question) {
        ChatContext context = buildContext(session, question);
        String answer = chatAnswerer.answer(context);

        ChatMessage assistantMessage =
                chatMessageWriter.saveTurn(session.getId(), question, answer);
        return new ChatMessageResponse(assistantMessage);
    }

    // 세션을 조회하고 본인 소유가 아니면 존재하지 않는 것으로 처리한다.
    private ChatSession findOwnedSession(Long userId, Long sessionId) {
        ChatSession session = chatSessionMapper.findById(sessionId);
        if (session == null || !session.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.CHAT_SESSION_NOT_FOUND);
        }
        return session;
    }

    // 레시피 정보와 최근 대화 이력에 현재 질문을 더해 AI 응답 생성용 컨텍스트를 구성한다.
    // 현재 질문은 아직 저장 전이므로(답변 성공 후 함께 저장) 메모리상 history 끝(가장 최근)에 추가한다.
    private ChatContext buildContext(ChatSession session, String question) {
        RecipeDetailResponse recipe =
                recipeService.getRecipeDetail(session.getRecipeId(), session.getUserId());

        List<String> ingredients = recipe.getIngredients().stream()
                .map(this::formatIngredient)
                .toList();

        List<String> steps = recipe.getSteps().stream()
                .map(RecipeStepResponse::getText)
                .toList();

        List<ChatMessage> history = new ArrayList<>(
                chatMessageMapper.findRecentBySession(session.getId(), MAX_HISTORY));
        Collections.reverse(history);
        history.add(transientUserMessage(session.getId(), question));

        return new ChatContext(
                recipe.getTitle(),
                ingredients,
                steps,
                history);
    }

    // 아직 저장하지 않은 현재 질문을 컨텍스트 전달용 메시지로 만든다.
    private ChatMessage transientUserMessage(Long sessionId, String content) {
        ChatMessage message = new ChatMessage();
        message.setSessionId(sessionId);
        message.setRole("user");
        message.setContent(content);
        return message;
    }

    private String formatIngredient(RecipeIngredientResponse ingredient) {
        if (ingredient.getAmount() == null || ingredient.getUnit() == null) {
            return ingredient.getName();
        }
        return "%s %s%s".formatted(ingredient.getName(), ingredient.getAmount(), ingredient.getUnit());
    }

    // 대화 내역 페이지 크기가 허용 범위인지 검증한다.
    private int validateLimit(Integer requestedLimit) {
        int limit = requestedLimit == null ? DEFAULT_LIMIT : requestedLimit;
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return limit;
    }

    // 디코딩된 커서의 messageId가 유효한 양수인지 검증한다.
    // (필드가 빈 커서는 정상 디코딩되지만 messageId가 없어, 검증 없이 쓰면 첫 페이지가 반복 조회됨)
    private Long resolveCursorMessageId(ChatMessageCursor cursor) {
        if (cursor == null) {
            return null;
        }
        Long messageId = cursor.getMessageId();
        if (messageId == null || messageId <= 0) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return messageId;
    }

    // 마지막 메시지 ID로 다음 페이지 커서를 만든다.
    private ChatMessageCursor createCursor(ChatMessage message) {
        ChatMessageCursor cursor = new ChatMessageCursor();
        cursor.setMessageId(message.getId());
        return cursor;
    }
}
