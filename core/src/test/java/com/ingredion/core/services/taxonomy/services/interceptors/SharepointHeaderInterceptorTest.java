package com.ingredion.core.services.taxonomy.services.interceptors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.apache.http.HttpException;
import org.apache.http.HttpRequest;
import org.apache.http.protocol.HttpContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ingredion.core.services.sharepoint.impl.TokenService;


@ExtendWith(MockitoExtension.class)
class SharepointHeaderInterceptorTest {
   @Mock
   private TokenService tokenService;
   @Mock
   private HttpRequest request;
   @Mock
   private HttpContext context;
   private SharepointHeaderInterceptor interceptor;
   @BeforeEach
   void setUp() {
       interceptor = new SharepointHeaderInterceptor(tokenService);
   }
   @Test
   void processShouldAddAuthorizationHeaderWhenAccessTokenIsValid() throws Exception {
       String accessToken = "valid-access-token";
       when(tokenService.getAccessToken()).thenReturn(accessToken);
       interceptor.process(request, context);
       verify(request).addHeader("Authorization", "Bearer " + accessToken);
       verify(tokenService).getAccessToken();
   }
   @Test
   void processShouldThrowHttpExceptionWhenAccessTokenIsNull() throws Exception {
       when(tokenService.getAccessToken()).thenReturn(null);
       HttpException exception = assertThrows(
               HttpException.class,
               () -> interceptor.process(request, context));
       assertEquals(
               "Failed to retrieve access token: Access token is null or empty",
               exception.getMessage());
   }
   @Test
   void processShouldThrowHttpExceptionWhenAccessTokenIsEmpty() throws Exception {
       when(tokenService.getAccessToken()).thenReturn("");
       HttpException exception = assertThrows(
               HttpException.class,
               () -> interceptor.process(request, context));
       assertEquals(
               "Failed to retrieve access token: Access token is null or empty",
               exception.getMessage());
   }
   @Test
   void processShouldThrowHttpExceptionWhenTokenServiceThrowsException() throws Exception {
       when(tokenService.getAccessToken())
               .thenThrow(new RuntimeException("Token generation failed"));
       HttpException exception = assertThrows(
               HttpException.class,
               () -> interceptor.process(request, context));
       assertEquals(
               "Failed to retrieve access token: Token generation failed",
               exception.getMessage());
   }
}