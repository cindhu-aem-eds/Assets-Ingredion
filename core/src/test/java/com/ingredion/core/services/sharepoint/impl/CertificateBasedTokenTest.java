/*
 * package com.ingredion.core.services.sharepoint.impl;
 * 
 * import static org.junit.jupiter.api.Assertions.*;
 * 
 * import java.security.KeyStore;
 * 
 * import org.apache.jackrabbit.api.security.user.Authorizable; import
 * org.apache.jackrabbit.api.security.user.UserManager; import
 * org.apache.sling.api.resource.ResourceResolver; import
 * org.apache.sling.api.resource.ResourceResolverFactory; import
 * org.junit.jupiter.api.BeforeEach; import org.junit.jupiter.api.Test; import
 * org.junit.jupiter.api.extension.ExtendWith; import org.mockito.InjectMocks;
 * import org.mockito.Mock; import org.mockito.junit.jupiter.MockitoExtension;
 * 
 * import com.adobe.granite.keystore.KeyStoreService; import
 * com.ingredion.core.services.sharepoint.impl.CertificateBasedToken.Config;
 * 
 * @ExtendWith(MockitoExtension.class) class CertificateBasedTokenTest {
 * 
 * @Mock private ResourceResolverFactory resolverFactory;
 * 
 * @Mock private KeyStoreService keyStoreService;
 * 
 * @Mock private ResourceResolver resourceResolver;
 * 
 * @Mock private UserManager userManager;
 * 
 * @Mock private Authorizable authorizable;
 * 
 * @Mock private KeyStore keyStore;
 * 
 * @InjectMocks private CertificateBasedToken certificateBasedToken;
 * 
 * private static final String TENANT_ID = "test-tenant-id";
 * 
 * private static final String CLIENT_ID = "test-client-id";
 * 
 * private static final String SCOPE =
 * "https://ingredion.sharepoint.com/.default";
 * 
 * private static final String SERVICE_USER = "aem-sharepoint-certificate-user";
 * 
 * private static final String KEYSTORE_ALIAS = "aem-sharepoint-cert";
 * 
 * private static final String KEY_PASSWORD = "testpassword";
 * 
 * 
 * @BeforeEach void setUp() throws Exception { setField("tenantId",TENANT_ID);
 * setField("clientId",CLIENT_ID); setField("scope",SCOPE);
 * setField("serviceUser",SERVICE_USER);
 * setField("keyStoreAlias",KEYSTORE_ALIAS);
 * setField("keyPassword",KEY_PASSWORD.toCharArray());
 * setField("cachedToken",null); setField("expiryTime",0L); }
 * 
 * 
 * private void setField(String string, String tenantId) { // TODO
 * Auto-generated method stub }
 * 
 * @Test void activate_shouldPopulateAllConfigFields() {
 * CertificateBasedToken.Config config = mockConfig();
 * certificateBasedToken.activate(config);
 * assertEquals(TENANT_ID,getField("tenantId"));
 * assertEquals(CLIENT_ID,getField("clientId"));
 * assertEquals(SCOPE,getField("scope"));
 * assertEquals(SERVICE_USER,getField("serviceUser"));
 * assertEquals(KEYSTORE_ALIAS,getField("keyStoreAlias")); }
 * 
 * private Config mockConfig() { // TODO Auto-generated method stub return null;
 * }
 * 
 * 
 * @Test void activate_shouldInvalidateCacheOnReactivation() {
 * setField("cachedToken", "old-token"); setField("expiryTime",
 * System.currentTimeMillis() + 60_000L);
 * certificateBasedToken.activate(mockConfig());
 * assertNull(getField("cachedToken")); assertEquals(0L,
 * getField("expiryTime")); }
 * 
 * @Test void invalidateToken_shouldClearTokenAndExpiry() {
 * setField("cachedToken", "some-token"); setField("expiryTime",
 * System.currentTimeMillis() + 60_000L);
 * certificateBasedToken.invalidateToken(); assertNull(getField("cachedToken"));
 * assertEquals(0L, getField("expiryTime")); }
 * 
 * @Test void getAccessToken_shouldReturnCachedTokenWhenValid() throws Exception
 * { setField("cachedToken", "valid-token"); setField("expiryTime",
 * System.currentTimeMillis() + 300_000L); String result =
 * certificateBasedToken.getAccessToken(); assertEquals("valid-token", result);
 * verifyNoInteractions(resolverFactory); }
 * 
 * }
 */