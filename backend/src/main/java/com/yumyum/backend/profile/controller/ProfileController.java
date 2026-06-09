package com.yumyum.backend.profile.controller;

import com.yumyum.backend.profile.dto.AvatarResponse;
import com.yumyum.backend.profile.dto.GoalPreviewRequest;
import com.yumyum.backend.profile.dto.GoalPreviewResponse;
import com.yumyum.backend.profile.dto.GoalRequest;
import com.yumyum.backend.profile.dto.ProfileResponse;
import com.yumyum.backend.profile.dto.UpdateBodyRequest;
import com.yumyum.backend.profile.dto.UpdateProfileRequest;
import com.yumyum.backend.profile.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "프로필·목표")
@RestController
@RequestMapping("/me")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ProfileController {

    private final ProfileService profileService;

    @Operation(summary = "내 프로필 조회", description = "닉네임·아바타·신체정보·목표·온보딩 여부 전체 반환. avatar_url은 S3 pre-signed URL(60분 유효).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @GetMapping
    public ResponseEntity<ProfileResponse> getProfile(@AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(profileService.getProfile(userId));
    }

    @Operation(summary = "닉네임·아바타 수정", description = "수정할 필드만 포함. 생략된 필드는 기존값 유지.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "수정 성공"),
            @ApiResponse(responseCode = "400", description = "유효성 검사 실패 (닉네임 길이 등)")
    })
    @PatchMapping
    public ResponseEntity<ProfileResponse> updateProfile(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(profileService.updateProfile(userId, request));
    }

    @Operation(summary = "신체정보 수정", description = "수정할 필드만 포함. 생략된 필드는 기존값 유지.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "수정 성공"),
            @ApiResponse(responseCode = "400", description = "유효성 검사 실패 (음수 등)")
    })
    @PatchMapping("/body")
    public ResponseEntity<ProfileResponse> updateBody(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody UpdateBodyRequest request) {
        return ResponseEntity.ok(profileService.updateBody(userId, request));
    }

    @Operation(summary = "추천 목표 미리보기",
               description = "신체정보를 기반으로 AI 권장 목표를 계산해 반환. 저장되지 않음. 온보딩 또는 목표 수정 전 참고용.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "계산 성공"),
            @ApiResponse(responseCode = "400", description = "유효성 검사 실패 (음수 등)")
    })
    @PostMapping("/goal/preview")
    public ResponseEntity<GoalPreviewResponse> previewGoal(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody GoalPreviewRequest request) {
        return ResponseEntity.ok(profileService.previewGoal(request));
    }

    @Operation(summary = "목표 확정·수정", description = "탄단지 비율 합계 = 100, 각 항목 ≤ 100.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "수정 성공"),
            @ApiResponse(responseCode = "400", description = "유효성 검사 실패 (탄단지 합계 불일치 등)")
    })
    @PutMapping("/goal")
    public ResponseEntity<ProfileResponse> updateGoal(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody GoalRequest request) {
        return ResponseEntity.ok(profileService.updateGoal(userId, request));
    }

    @Operation(summary = "프로필 사진 업로드",
               description = "S3에 업로드 후 pre-signed URL 반환 (60분 유효). S3 key는 DB에 저장되며 GET /me 조회 시 매번 새 URL로 변환됨.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "업로드 성공"),
            @ApiResponse(responseCode = "400", description = "파일 없음")
    })
    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AvatarResponse> uploadAvatar(
            @AuthenticationPrincipal Long userId,
            @RequestParam("photo") MultipartFile photo) {
        return ResponseEntity.ok(profileService.uploadAvatar(userId, photo));
    }

    @Operation(summary = "온보딩 완료", description = "is_onboarded = true 로 변경. 이후 로그인 응답에 is_onboarded: true 반환.")
    @ApiResponse(responseCode = "204", description = "완료")
    @PostMapping("/onboarding/complete")
    public ResponseEntity<Void> completeOnboarding(@AuthenticationPrincipal Long userId) {
        profileService.completeOnboarding(userId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "회원 탈퇴", description = "soft delete (deleted_at 기록). 30일 후 연관 데이터 hard delete. 30일 내 재로그인 시 계정 복구.")
    @ApiResponse(responseCode = "204", description = "탈퇴 완료")
    @DeleteMapping
    public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal Long userId) {
        profileService.deleteAccount(userId);
        return ResponseEntity.noContent().build();
    }
}
