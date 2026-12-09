package dev.linguago.core.auth

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Sesión OAuth en curso: validación del `state` del redirect (RFC 6749 §10.12). */
public class OAuthSessionTest {
    private fun session(): OAuthSession =
        OAuthSession().apply {
            start(OAuthLaunch(url = "https://auth", codeVerifier = "verifier-1", state = "state-1"))
        }

    @Test
    public fun `redirect con state correcto entrega el code`() =
        runTest {
            val session = session()

            session.resolve(AuthRedirect(code = "code-1", state = "state-1"))

            val redirect = session.await()
            assertEquals("code-1", redirect?.code)
            assertEquals("verifier-1", session.consumeVerifier())
        }

    @Test
    public fun `redirect con state ajeno se descarta y no corta la sesión`() =
        runTest {
            val session = session()

            session.resolve(AuthRedirect(code = "code-malo", state = "state-ajeno"))
            session.resolve(AuthRedirect(code = "code-bueno", state = "state-1"))

            assertEquals("code-bueno", session.await()?.code)
        }

    @Test
    public fun `error del idp con state correcto resuelve como null`() =
        runTest {
            val session = session()

            session.resolve(AuthRedirect(error = "access_denied", state = "state-1"))

            assertNull(session.await())
        }

    @Test
    public fun `redirect sin state se descarta si hay sesión en curso`() =
        runTest {
            val session = session()

            session.resolve(AuthRedirect(code = "code-1"))
            session.resolve(AuthRedirect(code = "code-2", state = "state-1"))

            assertEquals("code-2", session.await()?.code)
        }
}
