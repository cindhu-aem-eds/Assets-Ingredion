package com.ingredion.core.services.sharepoint.impl;

public interface TokenService {

	public String getAccessToken() throws Exception;

	void invalidateToken();

}
