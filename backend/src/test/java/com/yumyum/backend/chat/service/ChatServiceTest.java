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
import com.yumyum.backend.recipe.query.RecipeDetail;
import com.yumyum.backend.recipe.query.RecipeIngredient;
import com.yumyum.backend.recipe.query.RecipeStep;
import com.yumyum.backend.recipe.service.RecipeService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock ChatSessionMapper chatSessionMapper;
    @Mock ChatMessageMapper chatMessageMapper;
    @Mock ChatMessageCursorCodec chatMessageCursorCodec;
    @Mock RecipeService recipeService;
    @Mock ChatAnswerer chatAnswerer;
    @Mock ChatSessionFinder chatSessionFinder;
    @Mock ChatMessageWriter chatMessageWriter;
    @Mock ChatTurnGuard chatTurnGuard;
    @InjectMocks ChatService chatService;

    // 기존 세션이 있으면 새로 만들지 않고 그대로 반환한다.
    @Test
    @DisplayName("세션 get-or-create 성공 — 기존 세션 반환")
    void getOrCreateSession_existing() {
        when(recipeService.getRecipeDetail(1L, 3L)).thenReturn(recipeDetail());
        when(chatSessionMapper.findByUserAndRecipe(3L, 1L))
                .thenReturn(session(5L, 3L, 1L));

        ChatSessionResponse result = chatService.getOrCreateSession(3L, 1L);

        assertThat(result.getId()).isEqualTo(5L);
        assertThat(result.getRecipeId()).isEqualTo(1L);
        verify(chatSessionMapper, never()).insert(any());
    }

    // 세션이 없으면 새로 생성해서 반환한다.
    @Test
    @DisplayName("세션 get-or-create 성공 — 신규 생성")
    void getOrCreateSession_create() {
        when(recipeService.getRecipeDetail(1L, 3L)).thenReturn(recipeDetail());
        when(chatSessionMapper.findByUserAndRecipe(3L, 1L)).thenReturn(null);

        chatService.getOrCreateSession(3L, 1L);

        ArgumentCaptor<ChatSession> captor = ArgumentCaptor.forClass(ChatSession.class);
        verify(chatSessionMapper).insert(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(3L);
        assertThat(captor.getValue().getRecipeId()).isEqualTo(1L);
    }

    // 동시 요청으로 먼저 생성된 세션이 있으면 INSERT 충돌 시 재조회로 그 세션을 반환한다.
    @Test
    @DisplayName("세션 get-or-create — 동시 생성 충돌 → 재조회한 기존 세션 반환")
    void getOrCreateSession_concurrentCreate() {
        when(recipeService.getRecipeDetail(1L, 3L)).thenReturn(recipeDetail());
        when(chatSessionMapper.findByUserAndRecipe(3L, 1L)).thenReturn(null);
        doThrow(new DataIntegrityViolationException("duplicate"))
                .when(chatSessionMapper).insert(any());
        when(chatSessionFinder.findByUserAndRecipe(3L, 1L))
                .thenReturn(session(5L, 3L, 1L));

        ChatSessionResponse result = chatService.getOrCreateSession(3L, 1L);

        assertThat(result.getId()).isEqualTo(5L);
    }

    // 존재하지 않는 레시피에 대한 세션 생성은 레시피 조회 단계에서 막힌다.
    @Test
    @DisplayName("세션 get-or-create — 레시피 없음 → RECIPE_NOT_FOUND")
    void getOrCreateSession_recipeNotFound() {
        when(recipeService.getRecipeDetail(1L, 3L))
                .thenThrow(new BusinessException(ErrorCode.RECIPE_NOT_FOUND));

        assertThatThrownBy(() -> chatService.getOrCreateSession(3L, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.RECIPE_NOT_FOUND);

        verifyNoInteractions(chatSessionMapper);
    }

    // 존재하지 않는 세션의 대화 내역 조회는 거부된다.
    @Test
    @DisplayName("대화 내역 조회 — 세션 없음 → CHAT_SESSION_NOT_FOUND")
    void getMessages_sessionNotFound() {
        when(chatSessionMapper.findById(5L)).thenReturn(null);

        assertChatSessionNotFound(() -> chatService.getMessages(3L, 5L, null, null));

        verifyNoInteractions(chatMessageMapper);
    }

    // 다른 사용자의 세션은 존재하지 않는 것처럼 처리한다.
    @Test
    @DisplayName("대화 내역 조회 — 다른 사용자 소유 세션 → CHAT_SESSION_NOT_FOUND")
    void getMessages_notOwner() {
        when(chatSessionMapper.findById(5L)).thenReturn(session(5L, 3L, 1L));

        assertChatSessionNotFound(() -> chatService.getMessages(99L, 5L, null, null));

        verifyNoInteractions(chatMessageMapper);
    }

    // 허용 범위를 벗어난 페이지 크기는 거부한다.
    @Test
    @DisplayName("대화 내역 조회 — limit 범위 초과 → INVALID_INPUT")
    void getMessages_invalidLimit() {
        when(chatSessionMapper.findById(5L)).thenReturn(session(5L, 3L, 1L));

        assertInvalidInput(() -> chatService.getMessages(3L, 5L, null, 0));
        assertInvalidInput(() -> chatService.getMessages(3L, 5L, null, 101));

        verifyNoInteractions(chatMessageMapper);
    }

    // 커서 없이 조회하면 최근 메시지를 오래된 순으로 정렬해 반환한다.
    @Test
    @DisplayName("대화 내역 조회 성공 — 시간순 정렬, 다음 페이지 없음")
    void getMessages_basic() {
        when(chatSessionMapper.findById(5L)).thenReturn(session(5L, 3L, 1L));
        when(chatMessageCursorCodec.decode(null)).thenReturn(null);
        when(chatMessageMapper.findBySession(5L, null, 21))
                .thenReturn(List.of(
                        message(2L, "user", "안녕"),
                        message(1L, "assistant", "반갑습니다")));

        ChatMessageListResponse result = chatService.getMessages(3L, 5L, null, 20);

        assertThat(result.getItems()).hasSize(2);
        assertThat(result.getItems().get(0).getContent()).isEqualTo("반갑습니다");
        assertThat(result.getItems().get(1).getContent()).isEqualTo("안녕");
        assertThat(result.getNextCursor()).isNull();
    }

    // 조회 결과가 limit을 초과하면 가장 오래된 메시지로 다음 커서를 만든다.
    @Test
    @DisplayName("대화 내역 조회 성공 — 다음 페이지 커서 생성")
    void getMessages_hasNext() {
        when(chatSessionMapper.findById(5L)).thenReturn(session(5L, 3L, 1L));
        when(chatMessageCursorCodec.decode(null)).thenReturn(null);
        when(chatMessageMapper.findBySession(5L, null, 3))
                .thenReturn(List.of(
                        message(3L, "assistant", "3"),
                        message(2L, "user", "2"),
                        message(1L, "user", "1")));
        when(chatMessageCursorCodec.encode(any())).thenReturn("next-cursor");

        ChatMessageListResponse result = chatService.getMessages(3L, 5L, null, 2);

        assertThat(result.getItems()).hasSize(2);
        assertThat(result.getItems().get(0).getContent()).isEqualTo("2");
        assertThat(result.getItems().get(1).getContent()).isEqualTo("3");
        assertThat(result.getNextCursor()).isEqualTo("next-cursor");

        ArgumentCaptor<ChatMessageCursor> captor = ArgumentCaptor.forClass(ChatMessageCursor.class);
        verify(chatMessageCursorCodec).encode(captor.capture());
        assertThat(captor.getValue().getMessageId()).isEqualTo(2L);
    }

    // 전달된 커서를 디코딩해 조회 조건으로 사용한다.
    @Test
    @DisplayName("대화 내역 조회 성공 — 커서 조건 전달")
    void getMessages_withCursor() {
        when(chatSessionMapper.findById(5L)).thenReturn(session(5L, 3L, 1L));
        ChatMessageCursor cursor = new ChatMessageCursor();
        cursor.setMessageId(10L);
        when(chatMessageCursorCodec.decode("cursor-value")).thenReturn(cursor);
        when(chatMessageMapper.findBySession(5L, 10L, 21)).thenReturn(List.of());

        chatService.getMessages(3L, 5L, "cursor-value", 20);

        verify(chatMessageMapper).findBySession(5L, 10L, 21);
    }

    // 필드가 비어 있는(또는 0 이하) 커서는 정상 디코딩되어도 거부한다. (첫 페이지 반복 조회 방지)
    @Test
    @DisplayName("대화 내역 조회 — 커서 messageId 없음/0 이하 → INVALID_INPUT")
    void getMessages_invalidCursor() {
        when(chatSessionMapper.findById(5L)).thenReturn(session(5L, 3L, 1L));
        ChatMessageCursor emptyCursor = new ChatMessageCursor(); // messageId == null
        ChatMessageCursor zeroCursor = new ChatMessageCursor();
        zeroCursor.setMessageId(0L);
        when(chatMessageCursorCodec.decode("empty")).thenReturn(emptyCursor);
        when(chatMessageCursorCodec.decode("zero")).thenReturn(zeroCursor);

        assertInvalidInput(() -> chatService.getMessages(3L, 5L, "empty", 20));
        assertInvalidInput(() -> chatService.getMessages(3L, 5L, "zero", 20));

        verifyNoInteractions(chatMessageMapper);
    }

    // 존재하지 않는 세션에는 메시지를 보낼 수 없다. (락 진입 전에 막힌다)
    @Test
    @DisplayName("메시지 전송 — 세션 없음 → CHAT_SESSION_NOT_FOUND")
    void sendMessage_sessionNotFound() {
        when(chatSessionMapper.findById(5L)).thenReturn(null);

        assertChatSessionNotFound(() -> chatService.sendMessage(3L, 5L, sendRequest("질문")));

        verifyNoInteractions(chatTurnGuard, chatMessageWriter, chatAnswerer);
    }

    // 레시피·이력 컨텍스트로 AI 응답을 생성하고, 성공하면 질문과 답변을 한 트랜잭션으로 함께 저장한다.
    // 현재 질문은 저장 전이지만 메모리 컨텍스트의 마지막 메시지로 AI에 전달된다.
    @Test
    @DisplayName("메시지 전송 성공 — AI 응답 생성 후 질문과 답변을 함께 저장한다")
    void sendMessage_success() {
        when(chatSessionMapper.findById(5L)).thenReturn(session(5L, 3L, 1L));
        when(chatTurnGuard.runExclusively(eq(5L), any()))
                .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(1)).get());
        when(recipeService.getRecipeDetail(1L, 3L)).thenReturn(recipeDetail());
        when(chatMessageMapper.findRecentBySession(5L, 20))
                .thenReturn(List.of(message(100L, "assistant", "이전 답변")));
        when(chatAnswerer.answer(any())).thenReturn("AI 응답");
        when(chatMessageWriter.saveTurn(5L, "재료가 뭐야?", "AI 응답"))
                .thenReturn(message(102L, "assistant", "AI 응답"));

        ChatMessageResponse result = chatService.sendMessage(3L, 5L, sendRequest("재료가 뭐야?"));

        assertThat(result.getRole()).isEqualTo("assistant");
        assertThat(result.getContent()).isEqualTo("AI 응답");

        // 질문과 답변을 한 번에 저장한다 (AI 성공 후 단일 트랜잭션)
        verify(chatMessageWriter).saveTurn(5L, "재료가 뭐야?", "AI 응답");

        ArgumentCaptor<ChatContext> contextCaptor = ArgumentCaptor.forClass(ChatContext.class);
        verify(chatAnswerer).answer(contextCaptor.capture());
        ChatContext context = contextCaptor.getValue();
        assertThat(context.getRecipeTitle()).isEqualTo("김치찌개");
        assertThat(context.getIngredients()).containsExactly("김치 200.0g");
        assertThat(context.getSteps()).containsExactly("김치를 볶는다");
        assertThat(context.getQuestion()).isEqualTo("재료가 뭐야?");
        // 이전 이력 + 현재 질문(메모리상 추가)이 함께 전달된다
        assertThat(context.getHistory()).hasSize(2);
    }

    // AI 호출이 실패하면 질문도 답변도 저장하지 않는다. (답변 없는 고아 질문·재시도 중복 방지)
    @Test
    @DisplayName("메시지 전송 — AI 호출 실패 시 질문·답변 모두 저장하지 않는다")
    void sendMessage_aiFailure_savesNothing() {
        when(chatSessionMapper.findById(5L)).thenReturn(session(5L, 3L, 1L));
        when(chatTurnGuard.runExclusively(eq(5L), any()))
                .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(1)).get());
        when(recipeService.getRecipeDetail(1L, 3L)).thenReturn(recipeDetail());
        when(chatMessageMapper.findRecentBySession(5L, 20)).thenReturn(List.of());
        when(chatAnswerer.answer(any()))
                .thenThrow(new BusinessException(ErrorCode.AI_RESPONSE_FAILED));

        assertThatThrownBy(() -> chatService.sendMessage(3L, 5L, sendRequest("재료가 뭐야?")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);

        verifyNoInteractions(chatMessageWriter);
    }

    // 같은 세션이 처리 중이면(락 거부) 저장·AI 호출 없이 CHAT_IN_PROGRESS로 거부된다.
    @Test
    @DisplayName("메시지 전송 — 같은 세션 처리 중 → CHAT_IN_PROGRESS")
    void sendMessage_inProgress() {
        when(chatSessionMapper.findById(5L)).thenReturn(session(5L, 3L, 1L));
        when(chatTurnGuard.runExclusively(eq(5L), any()))
                .thenThrow(new BusinessException(ErrorCode.CHAT_IN_PROGRESS));

        assertThatThrownBy(() -> chatService.sendMessage(3L, 5L, sendRequest("질문")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.CHAT_IN_PROGRESS);

        verifyNoInteractions(chatMessageWriter, chatAnswerer);
    }

    private ChatSession session(Long id, Long userId, Long recipeId) {
        ChatSession session = new ChatSession();
        session.setId(id);
        session.setUserId(userId);
        session.setRecipeId(recipeId);
        session.setCreatedAt(LocalDateTime.of(2026, 6, 10, 12, 0));
        return session;
    }

    private ChatMessage message(Long id, String role, String content) {
        ChatMessage message = new ChatMessage();
        message.setId(id);
        message.setSessionId(5L);
        message.setRole(role);
        message.setContent(content);
        message.setCreatedAt(LocalDateTime.of(2026, 6, 10, 12, 0));
        return message;
    }

    private SendMessageRequest sendRequest(String content) {
        SendMessageRequest request = new SendMessageRequest();
        request.setContent(content);
        return request;
    }

    private RecipeDetailResponse recipeDetail() {
        RecipeDetail recipe = new RecipeDetail();
        recipe.setId(1L);
        recipe.setTitle("김치찌개");
        recipe.setSource("youtube");
        recipe.setStatus("live");

        RecipeIngredient ingredient = new RecipeIngredient();
        ingredient.setName("김치");
        ingredient.setAmount(200f);
        ingredient.setUnit("g");

        RecipeStep step = new RecipeStep();
        step.setOrderIdx(1);
        step.setText("김치를 볶는다");

        return new RecipeDetailResponse(
                recipe, List.of(), List.of(ingredient), List.of(step), false, false);
    }

    // 세션 없음 예외와 오류 코드를 함께 검증한다.
    private void assertChatSessionNotFound(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.CHAT_SESSION_NOT_FOUND);
    }

    // 잘못된 입력 예외와 오류 코드를 함께 검증한다.
    private void assertInvalidInput(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }
}
