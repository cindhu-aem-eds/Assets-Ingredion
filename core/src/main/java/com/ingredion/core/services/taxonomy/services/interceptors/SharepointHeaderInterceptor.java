package com.ingredion.core.services.taxonomy.services.interceptors;

import com.ingredion.core.services.sharepoint.impl.TokenService;
import org.apache.http.HttpException;
import org.apache.http.HttpRequest;
import org.apache.http.HttpRequestInterceptor;
import org.apache.http.protocol.HttpContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
 
import java.io.IOException;
 
public class SharepointHeaderInterceptor implements HttpRequestInterceptor {
    private static final Logger LOG = LoggerFactory.getLogger(SharepointHeaderInterceptor.class);
 
    private final TokenService tokenService;
 
    public SharepointHeaderInterceptor(TokenService tokenService) {
        this.tokenService = tokenService;
    }
 
    @Override
    public void process(HttpRequest request, HttpContext context) throws HttpException, IOException {
        LOG.info("Inside SharePoint Header Interceptor");
        try {
            String accessToken = tokenService.getAccessToken();
            LOG.info("acess Token in certificate : {}",accessToken);
            if (accessToken != null && !accessToken.isEmpty()) {
                request.addHeader("Authorization", "Bearer " + accessToken);
            } else {
                LOG.error("Access token is null or empty");
                throw new HttpException("Access token is null or empty");
            }
        } catch (Exception e) {
            LOG.error("Failed to retrieve access token: {}", e.getMessage(), e);
            throw new HttpException("Failed to retrieve access token: " + e.getMessage());
        }
    }
}