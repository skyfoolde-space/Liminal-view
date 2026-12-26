package com.foundfootage.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun savePreview(name: String) {
        val folder = System.getenv("FOOTAGE_QA_DIR") ?: return
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val image = Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(image))
            val file = File(folder, "$name.png")
            file.parentFile?.mkdirs()
            file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
            image.recycle()
        }
    }

    private fun tap(label: String) = compose.onNodeWithText(label).performClick()
    private fun waitForApp(): InstrumentModel {
        val model = compose.runOnIdle { ViewModelProvider(compose.activity)[InstrumentModel::class.java] }
        compose.waitUntil(12_000) { model.ready }
        return model
    }

    @Test fun archiveAndImportAreAvailableWithoutCameraAccess() {
        waitForApp()
        compose.onNodeWithText("Engineering preview").assertIsDisplayed()
        compose.onNodeWithText("Allow camera").assertHasClickAction()
        compose.onNodeWithContentDescription("Record video").assertIsNotEnabled()
        savePreview("camera-access")
        tap("Archive")
        compose.onNodeWithText("Import media").assertIsDisplayed().assertHasClickAction()
        savePreview("archive")
        tap("Camera")
        compose.onNodeWithText("Allow camera").assertIsDisplayed()
    }

    @Test fun equipmentSwapKeepsSceneAndDegradationIsAnIndependentChoice() {
        val model = waitForApp()
        tap("Looks")
        tap("Level B2")
        tap("Cameras")
        tap("Home VHS")
        tap("Wear")
        tap("Recovered")
        tap("Done")
        compose.runOnIdle {
            assertEquals("lot_b2",model.edit.selection.scene?.id)
            assertEquals("vhs_home",model.edit.recipe.profile.ref.id)
            assertEquals("liminal",model.edit.selection.atmosphere.id)
            assertEquals("recovered",model.edit.selection.condition.id)
            assertTrue(model.edit.recipe.nodes.any { it.ref.id == "tape_dropout" })
        }
        tap("Adjust")
        tap("Pristine")
        tap("Done")
        compose.runOnIdle { assertFalse(model.edit.recipe.nodes.any { it.ref.id == "tape_dropout" }) }
        tap("Photo")
        compose.onNodeWithContentDescription("Take photo").assertIsNotEnabled()
    }

    @Test @Config(qualifiers = "w851dp-h393dp-land-420dpi")
    fun landscapeCanNavigateWithoutCameraAccess() {
        waitForApp()
        savePreview("camera-landscape")
        compose.onNodeWithText("Archive").assertIsDisplayed().performClick()
        compose.onNodeWithText("Import media").assertIsDisplayed()
    }
}
