package dev.linguago.app.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dev.linguago.core.common.CryptoService
import dev.linguago.core.common.DispatcherProvider
import dev.linguago.core.common.NoOpCryptoService
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.security.SecureRandom
import java.time.Duration
import javax.inject.Singleton

/**
 * Wiring DI de auth (ADR-011): red (OkHttp), JSON del codec de tokens, el
 * motor OAuth/PKCE, el token store, el repositorio de sesión y el proveedor
 * real registrado en el mapa de `CloudProvider` (Strategy).
 * El proveedor de laboratorio (`dev_local`) se registra solo en debug, via
 * el módulo de variante del app. Vive en el composition root porque el plugin
 * de Hilt no puede aplicarse a un módulo KMP (misma decisión que en ADR-064).
 */
@Module
@InstallIn(SingletonComponent::class)
public object AuthModule {
    @Provides
    @Singleton
    public fun okHttp(): OkHttpClient =
        OkHttpClient
            .Builder()
            .connectTimeout(Duration.ofSeconds(30))
            .readTimeout(Duration.ofSeconds(60))
            .build()

    @Provides
    @Singleton
    public fun secureRandom(): SecureRandom = SecureRandom()

    @Provides
    @Singleton
    public fun cryptoService(): CryptoService =
        try {
            dev.linguago.core.auth
                .KeystoreCryptoService()
        } catch (error: Exception) {
            NoOpCryptoService()
        }

    @Provides
    @Singleton
    public fun json(): Json =
        Json {
            encodeDefaults = false
            // Las respuestas de OAuth/Drive incluyen campos que no modelamos
            // (scope, token_type, id_token…): ignorarlos evita fallar el canje.
            ignoreUnknownKeys = true
            isLenient = false
        }

    @Provides
    @Singleton
    public fun oauthSession(): dev.linguago.core.auth.OAuthSession =
        dev.linguago.core.auth
            .OAuthSession()

    @Provides
    @Singleton
    public fun pkceGenerator(
        secureRandom: SecureRandom,
        dispatchers: DispatcherProvider,
    ): dev.linguago.core.auth.PkceGenerator =
        dev.linguago.core.auth
            .PkceGenerator(secureRandom, dispatchers)

    @Provides
    @Singleton
    public fun tokenStore(
        @ApplicationContext context: Context,
        json: Json,
        crypto: CryptoService,
        dispatchers: DispatcherProvider,
    ): dev.linguago.core.auth.TokenStore =
        dev.linguago.core.auth
            .TokenStore(context, json, crypto, dispatchers)

    @Provides
    @Singleton
    public fun googleDriveRestClient(
        okHttp: OkHttpClient,
        engine: dev.linguago.core.auth.OAuthEngine,
        config: dev.linguago.core.auth.OAuthConfigSource,
        json: Json,
        dispatchers: DispatcherProvider,
    ): dev.linguago.core.auth.GoogleDriveRestClient =
        dev.linguago.core.auth
            .GoogleDriveRestClient(okHttp, engine, config, json, dispatchers)

    @Provides
    @Singleton
    public fun googleDriveCloudProvider(
        restClient: dev.linguago.core.auth.GoogleDriveRestClient,
        tokenStore: dev.linguago.core.auth.TokenReader,
    ): dev.linguago.core.auth.GoogleDriveCloudProvider =
        dev.linguago.core.auth
            .GoogleDriveCloudProvider(restClient, tokenStore)

    @Provides
    @IntoMap
    @Singleton
    @CloudProviderKey("google_drive")
    public fun googleDriveProvider(provider: dev.linguago.core.auth.GoogleDriveCloudProvider): dev.linguago.core.sync.CloudProvider =
        provider

    @Provides
    @Singleton
    public fun oauthEngine(
        okHttp: OkHttpClient,
        config: dev.linguago.core.auth.OAuthConfigSource,
        pkce: dev.linguago.core.auth.PkceGenerator,
        tokens: dev.linguago.core.auth.TokenReader,
        json: Json,
        dispatchers: DispatcherProvider,
    ): dev.linguago.core.auth.OAuthEngine =
        dev.linguago.core.auth
            .OAuthEngine(okHttp, config, pkce, tokens, json, dispatchers)

    @Provides
    @Singleton
    public fun authRepository(
        tokenStore: dev.linguago.core.auth.TokenStore,
        engine: dev.linguago.core.auth.OAuthEngine,
        config: dev.linguago.core.auth.OAuthConfigSource,
        session: dev.linguago.core.auth.OAuthSession,
        devProvider: dev.linguago.core.auth.DevCloudProvider,
        @javax.inject.Named("dev_cloud_enabled") devEnabled: Boolean,
        dispatchers: DispatcherProvider,
    ): dev.linguago.core.auth.AuthRepository =
        dev.linguago.core.auth
            .AuthRepository(tokenStore, engine, config, session, devProvider, devEnabled, dispatchers)

    @Provides
    @Singleton
    public fun devCloudProvider(
        @ApplicationContext context: Context,
        dispatchers: DispatcherProvider,
    ): dev.linguago.core.auth.DevCloudProvider =
        dev.linguago.core.auth
            .DevCloudProvider(context, dispatchers)
}
