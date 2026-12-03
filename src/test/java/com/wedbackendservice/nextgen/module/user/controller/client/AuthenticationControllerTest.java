package com.wedbackendservice.nextgen.module.user.controller.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.wedbackendservice.nextgen.module.user.dto.client.request.LoginInitiateRequest;
import com.wedbackendservice.nextgen.module.user.dto.client.request.LoginVerifyOtpRequest;
import com.wedbackendservice.nextgen.module.user.dto.client.request.RefreshTokenRequest;
import com.wedbackendservice.nextgen.module.user.dto.client.request.RegisterVerifyOtpRequest;
import com.wedbackendservice.nextgen.module.user.dto.client.response.LoginInitiateResponse;
import com.wedbackendservice.nextgen.module.user.dto.client.response.LoginVerifyOtpResponse;
import com.wedbackendservice.nextgen.module.user.dto.client.response.RefreshTokenResponse;
import com.wedbackendservice.nextgen.module.user.dto.client.response.RegisterVerifyOtpResponse;
import com.wedbackendservice.nextgen.module.user.service.client.AuthenticationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;

@ExtendWith(MockitoExtension.class)
class AuthenticationControllerTest {

  @Mock private AuthenticationService authenticationService;

  private AuthenticationController controller;

  @BeforeEach
  void setUp() {
    controller = new AuthenticationController(authenticationService);
  }

  @Test
  void loginInitiate_directLogin_setsHttpOnlyCookieAndOmitsRefreshTokenFromJson() {
    when(authenticationService.initiateLogin(any()))
        .thenReturn(
            LoginInitiateResponse.builder()
                .otpRequired(false)
                .accessToken("access-jwt")
                .refreshToken("raw-refresh-jwt")
                .expiresIn(1800L)
                .build());

    MockHttpServletResponse httpResponse = new MockHttpServletResponse();
    var res =
        controller.loginInitiate(
            LoginInitiateRequest.builder().identity("user@example.com").password("secret").build(),
            httpResponse);

    assertThat(res.getData().getAccessToken()).isEqualTo("access-jwt");
    assertThat(res.getData().getRefreshToken()).isNull();
    assertThat(httpResponse.getHeader(HttpHeaders.SET_COOKIE))
        .contains("nextgen_refresh_token=raw-refresh-jwt")
        .contains("HttpOnly");
  }

  @Test
  void loginVerifyOtp_setsHttpOnlyCookieAndOmitsRefreshTokenFromJson() {
    when(authenticationService.verifyLoginOtp(any()))
        .thenReturn(
            LoginVerifyOtpResponse.builder()
                .accessToken("access-otp")
                .refreshToken("refresh-otp")
                .expiresIn(1800L)
                .build());

    MockHttpServletResponse httpResponse = new MockHttpServletResponse();
    var res =
        controller.loginVerifyOtp(
            LoginVerifyOtpRequest.builder().sessionToken("sess").otpCode("123456").build(),
            httpResponse);

    assertThat(res.getData().getAccessToken()).isEqualTo("access-otp");
    assertThat(res.getData().getRefreshToken()).isNull();
    assertThat(httpResponse.getHeader(HttpHeaders.SET_COOKIE))
        .contains("nextgen_refresh_token=refresh-otp")
        .contains("HttpOnly");
  }

  @Test
  void registerVerifyOtp_setsHttpOnlyCookieAndOmitsRefreshTokenFromJson() {
    when(authenticationService.verifyRegisterOtp(any()))
        .thenReturn(
            RegisterVerifyOtpResponse.builder()
                .accessToken("access-reg")
                .refreshToken("refresh-reg")
                .expiresIn(1800L)
                .build());

    MockHttpServletResponse httpResponse = new MockHttpServletResponse();
    var res =
        controller.registerVerifyOtp(
            RegisterVerifyOtpRequest.builder().registrationToken("reg").otpCode("123456").build(),
            httpResponse);

    assertThat(res.getData().getAccessToken()).isEqualTo("access-reg");
    assertThat(res.getData().getRefreshToken()).isNull();
    assertThat(httpResponse.getHeader(HttpHeaders.SET_COOKIE))
        .contains("nextgen_refresh_token=refresh-reg")
        .contains("HttpOnly");
  }

  @Test
  void refreshToken_setsHttpOnlyCookieAndOmitsRefreshTokenFromJson() throws Exception {
    when(authenticationService.refreshAccessToken(any(RefreshTokenRequest.class)))
        .thenReturn(
            RefreshTokenResponse.builder()
                .accessToken("new-access")
                .refreshToken("rotated-refresh")
                .expiresIn(1800L)
                .build());

    MockHttpServletResponse httpResponse = new MockHttpServletResponse();
    var res = controller.refreshToken(null, "old-cookie-refresh", httpResponse);

    assertThat(res.getData().getAccessToken()).isEqualTo("new-access");
    assertThat(res.getData().getRefreshToken()).isNull();
    assertThat(httpResponse.getHeader(HttpHeaders.SET_COOKIE))
        .contains("nextgen_refresh_token=rotated-refresh")
        .contains("HttpOnly");
  }
}
