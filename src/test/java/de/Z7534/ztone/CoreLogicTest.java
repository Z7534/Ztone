package de.Z7534.ztone;

import de.Z7534.ztone.claims.manager.ClaimMapRenderer;
import de.Z7534.ztone.util.GitHubUpdateChecker;
import de.Z7534.ztone.util.SmallCapsUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CoreLogicTest {

    @Test
    void claimMapCursorDirectionMatchesMinecraftYaw() {
        assertEquals((byte) 0, ClaimMapRenderer.yawToCursorDirection(0f));     // South
        assertEquals((byte) 4, ClaimMapRenderer.yawToCursorDirection(90f));    // West
        assertEquals((byte) 8, ClaimMapRenderer.yawToCursorDirection(180f));   // North
        assertEquals((byte) 8, ClaimMapRenderer.yawToCursorDirection(-180f));  // North
        assertEquals((byte) 12, ClaimMapRenderer.yawToCursorDirection(270f));  // East
        assertEquals((byte) 12, ClaimMapRenderer.yawToCursorDirection(-90f));  // East
    }

    @Test
    void claimMapSubChunkCoordStaysInsideCenterChunk() {
        assertEquals((byte) -7, ClaimMapRenderer.subChunkToCursorCoord(0.0));
        assertEquals((byte) 0, ClaimMapRenderer.subChunkToCursorCoord(8.0));
        assertEquals((byte) 7, ClaimMapRenderer.subChunkToCursorCoord(15.9));
    }

    @Test
    void updateCheckerSemverComparison() {
        assertTrue(GitHubUpdateChecker.isNewerVersion("v1.3.0", "1.2.0"));
        assertTrue(GitHubUpdateChecker.isNewerVersion("v1.2.1", "1.2.0"));
        assertFalse(GitHubUpdateChecker.isNewerVersion("v1.2.0", "1.2.0"));
        assertFalse(GitHubUpdateChecker.isNewerVersion("v1.1.9", "1.2.0"));
    }

    @Test
    void smallCapsPreservesFormattingCodes() {
        String converted = SmallCapsUtil.toSmallCaps("§aHallo <red>Welt</red>");
        assertTrue(converted.startsWith("§a"));
        assertTrue(converted.contains("<red>"));
        assertTrue(converted.contains("</red>"));
        assertNotEquals("§aHallo <red>Welt</red>", converted);
    }
}
