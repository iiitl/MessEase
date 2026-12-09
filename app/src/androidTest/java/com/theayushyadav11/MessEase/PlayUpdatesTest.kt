package com.theayushyadav11.MessEase

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.play.core.appupdate.testing.FakeAppUpdateManager
import com.google.android.play.core.install.model.AppUpdateType
import com.theayushyadav11.MessEase.utils.PlayUpdates
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlayUpdatesTest {

    private val manager =
        FakeAppUpdateManager(InstrumentationRegistry.getInstrumentation().targetContext)

    @Test
    fun aReleaseAtTheRequiredPriorityMustBeInstalled() = runBlocking {
        manager.setUpdateAvailable(NEXT_VERSION_CODE)
        manager.setUpdatePriority(PlayUpdates.REQUIRED_PRIORITY)
        assertNotNull(PlayUpdates.requiredUpdate(manager))

        manager.setUpdatePriority(5)
        assertNotNull(PlayUpdates.requiredUpdate(manager))
    }

    @Test
    fun aLowerPriorityIsLeftToPlay() = runBlocking {
        manager.setUpdateAvailable(NEXT_VERSION_CODE)
        manager.setUpdatePriority(PlayUpdates.REQUIRED_PRIORITY - 1)
        assertNull(PlayUpdates.requiredUpdate(manager))
    }

    @Test
    fun noUpdateMeansNothingToInstall() = runBlocking {
        manager.setUpdateNotAvailable()
        assertNull(PlayUpdates.requiredUpdate(manager))
    }

    @Test
    fun anUpdatePlayWontInstallImmediatelyIsSkipped() = runBlocking {
        manager.setUpdateAvailable(NEXT_VERSION_CODE, AppUpdateType.FLEXIBLE)
        manager.setUpdatePriority(5)
        assertNull(PlayUpdates.requiredUpdate(manager))
    }

    private companion object {
        const val NEXT_VERSION_CODE = 1_000
    }
}
