package dev.linguago.core.auth

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sesión OAuth en curso (ADR-011): el ViewModel arma el launch, la actividad
 * de callback (app module) resuelve el redirect, y el repositorio consume el
 * desenlace. Solo existe una sesión OAuth a la vez.
 */
@Singleton
public class OAuthSession
    @Inject
    constructor() {
        private var deferred: CompletableDeferred<AuthRedirect> = CompletableDeferred()
        private var verifier: String? = null
        private var expectedState: String? = null

        /** Inicia una sesión nueva: guarda el verificador, el state y el wait pendiente. */
        public fun start(launch: OAuthLaunch) {
            verifier = launch.codeVerifier
            expectedState = launch.state
            deferred = CompletableDeferred()
        }

        /**
         * Llamado desde OAuthCallbackActivity. Descarta redirects cuyo `state`
         * no coincide con la sesión en curso (callbacks viejos o inyectados por
         * otra app): el callback es exported y cualquiera puede invocarlo.
         */
        public fun resolve(redirect: AuthRedirect?) {
            if (redirect == null) {
                deferred.complete(AuthRedirect(error = "sin_redirect"))
                return
            }
            val expected = expectedState
            if (expected != null && redirect.state != expected) return
            deferred.complete(redirect)
        }

        /**
         * Devuelve el redirect resuelto (máximo de 10 min de navegador
         * abierto) o `null` si no llegó nada usable. El verificador PKCE
         * queda disponible para `consumeVerifier()` al hacer el canje.
         */
        public suspend fun await(): AuthRedirect? {
            val redirect =
                withTimeoutOrNull(SESSION_TIMEOUT_MILLIS) {
                    deferred.await()
                } ?: run {
                    deferred = CompletableDeferred()
                    return null
                }
            return when {
                redirect.error != null || redirect.code == null -> null
                else -> redirect
            }
        }

        /** Verificador PKCE ligado a esta sesión (null si ya se consumió). */
        public fun consumeVerifier(): String? {
            val value = verifier
            verifier = null
            return value
        }

        private companion object {
            const val SESSION_TIMEOUT_MILLIS: Long = 10 * 60 * 1000L
        }
    }
