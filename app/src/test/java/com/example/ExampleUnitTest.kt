package com.example

import com.example.data.SpotifyTokenState
import com.example.util.formatDurationMs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun formatDurationMs_formatsCorrectly() {
    assertEquals("0:00", formatDurationMs(0L))
    assertEquals("0:42", formatDurationMs(42_000L))
    assertEquals("3:45", formatDurationMs(225_000L))
    assertEquals("1:02:05", formatDurationMs(3_725_000L))
  }

  @Test
  fun spotifyTokenState_authenticationCheck() {
    assertFalse(SpotifyTokenState().isAuthenticated)
    assertTrue(SpotifyTokenState(accessToken = "tok").isAuthenticated)
    assertTrue(SpotifyTokenState(refreshToken = "ref").isAuthenticated)
  }
}
