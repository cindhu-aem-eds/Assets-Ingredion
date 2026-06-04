package com.ingredion.core.services.sharepoint.impl;

import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.*;

import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;
import org.apache.jackrabbit.api.security.user.Authorizable;
import org.apache.jackrabbit.api.security.user.UserManager;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.adobe.granite.keystore.KeyStoreService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.util.Base64URL;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

@Component(service = TokenService.class, immediate = true)
@Designate(ocd = CertificateBasedToken.Config.class)
public class CertificateBasedToken implements TokenService {

	private static final Logger LOG = LoggerFactory.getLogger(CertificateBasedToken.class);

	@ObjectClassDefinition(name = "SharePoint Certificate Token Configuration", description = "OAuth2 certificate-based token configuration for SharePoint.")
	public @interface Config {

		@AttributeDefinition(name = "Tenant ID", description = "Azure AD Tenant ID (GUID).")
		String tenantId() default "";

		@AttributeDefinition(name = "Client ID", description = "Azure AD App Registration Client ID.")
		String clientId() default "";

		@AttributeDefinition(name = "Scope", description = "e.g. https://<tenant>.sharepoint.com/.default")
		String scope() default "";

		@AttributeDefinition(name = "Service User", description = "AEM service user ID who owns the KeyStore. e.g. aem-sharepoint-certificate-user")
		String serviceUser() default "aem-sharepoint-certificate-user";

		@AttributeDefinition(name = "KeyStore Alias", description = "Alias of the certificate in the KeyStore. e.g. aem-sharepoint-cert")
		String keyStoreAlias() default "aem-sharepoint-cert";

		@AttributeDefinition(name = "Key Password", description = "Password for the private key entry.", type = AttributeType.PASSWORD)
		String keyPassword() default "";
	}

	@Reference
	private ResourceResolverFactory resolverFactory;

	@Reference
	private KeyStoreService keyStoreService;

	private String tenantId;
	private String clientId;
	private String scope;
	private String serviceUser;
	private String keyStoreAlias;
	private char[] keyPassword;

	private volatile String cachedToken;
	private volatile long expiryTime;

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Activate
	@Modified
	protected void activate(Config config) {
		this.tenantId = config.tenantId();
		this.clientId = config.clientId();
		this.scope = config.scope();
		this.serviceUser = config.serviceUser();
		this.keyStoreAlias = config.keyStoreAlias();
		this.keyPassword = config.keyPassword().toCharArray();

		this.cachedToken = null;
		this.expiryTime = 0L;

		LOG.info("CertificateBasedToken activated. tenantId={}, clientId={}, " + "serviceUser={}, alias={}, scope={}",
				tenantId, clientId, serviceUser, keyStoreAlias, scope);
	}

	
	@Override
	public synchronized String getAccessToken() throws Exception {

		if (cachedToken != null && System.currentTimeMillis() < expiryTime) {
			LOG.debug("Returning cached token. Expires in {} ms.", expiryTime - System.currentTimeMillis());
			return cachedToken;
		}

		LOG.info("Cache miss or expired — acquiring new token from Azure AD.");

		validateConfig();

		// Load key material from AEM KeyStore
		KeyMaterial km = loadKeyMaterial();

		// Build signed JWT client assertion
		String jwt = generateJWT(km.privateKey, km.certificate);
		LOG.debug("Client assertion JWT generated successfully.");

		// POST to Azure AD token endpoint
		String tokenUrl = "https://login.microsoftonline.com/" + tenantId + "/oauth2/v2.0/token";
		LOG.info("Requesting token from: {}", tokenUrl);

		HttpPost post = new HttpPost(tokenUrl);
		List<BasicNameValuePair> params = List.of(new BasicNameValuePair("client_id", clientId),
				new BasicNameValuePair("scope", scope), new BasicNameValuePair("grant_type", "client_credentials"),
				new BasicNameValuePair("client_assertion_type",
						"urn:ietf:params:oauth:client-assertion-type:jwt-bearer"),
				new BasicNameValuePair("client_assertion", jwt));
		post.setEntity(new UrlEncodedFormEntity(params));

		try (CloseableHttpClient client = HttpClients.createDefault();
				CloseableHttpResponse response = client.execute(post)) {

			int statusCode = response.getStatusLine().getStatusCode();
			String json = EntityUtils.toString(response.getEntity(), "UTF-8");

			LOG.info("Token endpoint responded with HTTP {}", statusCode);

			if (statusCode != 200) {
				LOG.error("Token request failed. HTTP {}. Response: {}", statusCode, json);
				throw new RuntimeException("Token API failed with HTTP " + statusCode + ": " + json);
			}

			// Parse response
			JsonNode node = objectMapper.readTree(json);

			JsonNode tokenNode = node.get("access_token");
			JsonNode expiresNode = node.get("expires_in");

			if (tokenNode == null || tokenNode.isNull()) {
				LOG.error("Token response missing 'access_token' field. Response: {}", json);
				throw new RuntimeException("Token response did not contain access_token.");
			}

			cachedToken = tokenNode.asText();
			int expiresIn = (expiresNode != null) ? expiresNode.asInt(3600) : 3600;
			expiryTime = System.currentTimeMillis() + ((expiresIn - 60L) * 1000L);

			LOG.info("Access token acquired and cached. Expires in {} seconds.", expiresIn);
			return cachedToken;
		}
	}

	@Override
	public void invalidateToken() {
		this.cachedToken = null;
		this.expiryTime = 0L;
		LOG.info("Token cache manually invalidated.");
	}

	private KeyMaterial loadKeyMaterial() throws Exception {
		LOG.info("Loading KeyMaterial from KeyStore. serviceUser={}, alias={}", serviceUser, keyStoreAlias);

		Map<String, Object> auth = Map.of(ResourceResolverFactory.SUBSERVICE, serviceUser);

		try (ResourceResolver resolver = resolverFactory.getServiceResourceResolver(auth)) {

			UserManager userManager = resolver.adaptTo(UserManager.class);
			if (userManager == null) {
				throw new IllegalStateException("Unable to adapt ResourceResolver to UserManager. "
						+ "Check service user mapping for: " + serviceUser);
			}

			Authorizable authorizable = userManager.getAuthorizable(serviceUser);
			if (authorizable == null) {
				throw new IllegalStateException("Service user not found in repository: " + serviceUser);
			}

			KeyStore keyStore = keyStoreService.getKeyStore(resolver, authorizable.getID());
			if (keyStore == null) {
				throw new IllegalStateException("No KeyStore found for service user: " + serviceUser
						+ ". Please upload the PFX via AEM KeyStore console.");
			}

			// Use configured alias
			if (!keyStore.containsAlias(keyStoreAlias)) {
				throw new IllegalStateException("Alias '" + keyStoreAlias + "' not found in KeyStore for user: "
						+ serviceUser + ". Available aliases: " + Collections.list(keyStore.aliases()));
			}

			PrivateKey key = (PrivateKey) keyStore.getKey(keyStoreAlias, keyPassword);
			if (key == null) {
				throw new IllegalStateException(
						"Private key is null for alias '" + keyStoreAlias + "'. Verify the key password is correct.");
			}

			X509Certificate cert = (X509Certificate) keyStore.getCertificate(keyStoreAlias);
			if (cert == null) {
				throw new IllegalStateException("Certificate is null for alias '" + keyStoreAlias
						+ "'. Verify the PFX contains both private key and certificate.");
			}

			LOG.info("KeyMaterial loaded successfully. alias={}, subject={}, notAfter={}", keyStoreAlias,
					cert.getSubjectDN(), cert.getNotAfter());
			return new KeyMaterial(key, cert);
		}
	}

	private String generateJWT(PrivateKey key, X509Certificate cert) throws Exception {
		long now = System.currentTimeMillis();

		byte[] thumbprint = MessageDigest.getInstance("SHA-1").digest(cert.getEncoded());

		JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.RS256).x509CertThumbprint(Base64URL.encode(thumbprint))
				.type(JOSEObjectType.JWT).build();

		String audience = "https://login.microsoftonline.com/" + tenantId + "/oauth2/v2.0/token";

		JWTClaimsSet claims = new JWTClaimsSet.Builder().issuer(clientId).subject(clientId).audience(audience)
				.jwtID(UUID.randomUUID().toString()).issueTime(new Date(now)).notBeforeTime(new Date(now - 60_000L))
				.expirationTime(new Date(now + 9 * 60_000L)).build();

		SignedJWT signedJWT = new SignedJWT(header, claims);
		signedJWT.sign(new RSASSASigner(key));

		LOG.debug("JWT signed. iss={}, aud={}", clientId, audience);
		return signedJWT.serialize();
	}

	private void validateConfig() {
		if (tenantId == null || tenantId.isBlank())
			throw new IllegalStateException("CertificateBasedToken: tenantId is not configured.");
		if (clientId == null || clientId.isBlank())
			throw new IllegalStateException("CertificateBasedToken: clientId is not configured.");
		if (scope == null || scope.isBlank())
			throw new IllegalStateException("CertificateBasedToken: scope is not configured.");
		if (serviceUser == null || serviceUser.isBlank())
			throw new IllegalStateException("CertificateBasedToken: serviceUser is not configured.");
		if (keyStoreAlias == null || keyStoreAlias.isBlank())
			throw new IllegalStateException("CertificateBasedToken: keyStoreAlias is not configured.");
	}

	private static class KeyMaterial {
		final PrivateKey privateKey;
		final X509Certificate certificate;

		KeyMaterial(PrivateKey key, X509Certificate cert) {
			this.privateKey = key;
			this.certificate = cert;
		}
	}
}