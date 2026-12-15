package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.FirebaseAiRepository
import com.example.ai.ModelConfig
import com.example.model.AspectRatioOption
import com.example.model.CameraLightPreset
import com.example.model.ContentTypePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context is Lumivo`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Lumivo", appName)
    }

    @Test
    fun `studio presets expose all 24 content types and 5 aspect ratios`() {
        assertEquals(24, ContentTypePreset.entries.size)
        assertEquals(5, AspectRatioOption.entries.size)
        assertEquals("gemini-nano-banana-2.1", ModelConfig.IMAGE_MODEL_ID)
        assertEquals("gemini-4-hydrogen", ModelConfig.TEXT_PRIMARY_MODEL_ID)
        assertEquals("gemini-omni-1.2-flash", ModelConfig.VIDEO_MODEL_ID)
    }

    @Test
    fun `compose prompt includes preset and camera directives`() {
        val repo = FirebaseAiRepository()
        val prompt = repo.composeGenerationPrompt(
            userPrompt = "Un faro sobre un acantilado",
            contentType = ContentTypePreset.CYBERPUNK,
            cameraLight = CameraLightPreset.NEON,
            referenceCount = 2,
            variantIndex = 0,
            totalVariants = 2
        )
        assertTrue(prompt.contains("Un faro sobre un acantilado"))
        assertTrue(prompt.contains("cyberpunk", ignoreCase = true))
        assertTrue(prompt.contains("neón", ignoreCase = true))
        assertTrue(prompt.contains("2 imágenes de referencia"))
        assertFalse(repo.capabilities.supportsSvgOutput)
        assertFalse(repo.capabilities.supportsTransparentBackground)
    }
}
