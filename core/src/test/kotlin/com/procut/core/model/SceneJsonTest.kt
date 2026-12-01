package com.procut.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneJsonTest {
    private fun sampleScene(): ProjectScene {
        val media = MediaRef("m1", "content://x/1", MediaKind.VIDEO, "a.mp4", "video/mp4", 5000, 1920, 1080, 90, 1234, true)
        val clip = Clip("c1", "m1", startMs = 1000, durationMs = 4000, speed = 2f)
        val track = Track("t1", TrackType.VIDEO, "Main", clips = listOf(clip))
        return ProjectScene(aspect = AspectRatio.R9_16, frameRate = 60, mediaPool = listOf(media), tracks = listOf(track))
    }

    @Test fun sceneRoundTrip() {
        val scene = sampleScene()
        assertEquals(scene, SceneJson.decodeScene(SceneJson.encodeScene(scene)))
    }

    @Test fun durationAndDraftState() {
        val scene = sampleScene()
        assertEquals(5000L, scene.durationMs)
        assertTrue(scene.hasClips)
        assertFalse(ProjectScene.empty(AspectRatio.R16_9, 30).hasClips)
        assertEquals(0L, ProjectScene.empty(AspectRatio.R16_9, 30).durationMs)
    }

    @Test fun envelopeRoundTrip() {
        val env = ProjectEnvelope(name = "Test", createdAt = 42, scene = sampleScene())
        assertEquals(env, SceneJson.decodeEnvelope(SceneJson.encodeEnvelope(env)))
    }

    @Test fun invalidEnvelopeIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { SceneJson.decodeEnvelope("not json") }
        assertThrows(IllegalArgumentException::class.java) { SceneJson.decodeEnvelope("""{"format":99,"name":"x","createdAt":1,"scene":{}}""") }
    }

    @Test fun unknownKeysAreIgnored() {
        val text = SceneJson.encodeScene(ProjectScene.empty(AspectRatio.R1_1, 24)).replaceFirst("{", "{\"future\":1,")
        assertEquals(24, SceneJson.decodeScene(text).frameRate)
    }

    @Test fun invalidAspectRejected() {
        assertThrows(IllegalArgumentException::class.java) { AspectRatio(0, 9) }
    }
}
