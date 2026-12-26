package com.foundfootage.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.foundfootage.media.MediaInspector
import com.foundfootage.presets.PresetCodec
import com.foundfootage.presets.edit
import com.foundfootage.projects.MediaKind
import com.foundfootage.projects.ProjectState
import com.foundfootage.render_core.Ref
import com.foundfootage.render_core.Tier
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Only a generated two-color chart. Does not use the camera, microphone or any existing media. */
@RunWith(AndroidJUnit4::class)
class StudioDeviceTest {
    @Test fun photoRoundTripKeepsPrivateOriginalAndPublishesExactlyOnce() = runBlocking(Dispatchers.IO) {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as FoundFootage
        val repository = app.repository
        app.recovery.await()
        val edit = app.catalog.edit(app.catalog.neutral(Ref("hi8_field"), 120)).copy(tier = Tier.SD)
        val snapshot = PresetCodec().encodeEdit(edit)
        val target = repository.begin(MediaKind.PHOTO, snapshot, imported = true)
        var output: String? = null
        try {
            writeChart(target.file)
            val original = target.file.inputStream().use(::digestOf)
            repository.finalizing(target.id)
            repository.complete(target.id, MediaInspector.inspect(target.file).toProjectInfo())
            val address = checkNotNull(repository.render(target.id) { item, temp, checkpoint ->
                renderDerivative(app,item,edit,temp,checkpoint)
            })
            output = address
            val result = checkNotNull(repository.get(target.id))
            assertEquals(ProjectState.READY,result.state)
            assertEquals(snapshot,repository.derivativeRecipe(target.id,address))
            assertEquals(original,target.file.inputStream().use(::digestOf))
            assertEquals(listOf(address),result.derivatives)
            val image = checkNotNull(app.contentResolver.openInputStream(Uri.parse(address))).use {
                checkNotNull(BitmapFactory.decodeStream(it))
            }
            assertEquals(720,image.width)
            assertEquals(960,image.height)
            val top = image.getPixel(360,120)
            val bottom = image.getPixel(360,840)
            assertTrue(Color.red(top) > Color.blue(top))
            assertTrue(Color.blue(bottom) > Color.red(bottom))
            image.recycle()
        } finally {
            output?.let { app.contentResolver.delete(Uri.parse(it),null,null) }
            repository.failCapture(target.id)
            repository.deleteProject(target.id)
        }
    }

    private fun writeChart(file: File) {
        val image = Bitmap.createBitmap(240,320,Bitmap.Config.ARGB_8888)
        image.eraseColor(Color.BLUE)
        image.setPixels(IntArray(240*160) { Color.RED },0,240,0,0,240,160)
        file.outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG,100,it)) }
        image.recycle()
    }
}
