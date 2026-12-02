package com.labibrafat.sidekick

import android.hardware.camera2.CameraCharacteristics
import com.labibrafat.sidekick.services.SidekickService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashlightControllerTest {

    private class FakeTorchGateway(
        private val cameras: LinkedHashMap<String, SidekickService.CameraFlashInfo>,
    ) : SidekickService.TorchGateway {
        var onChanged: ((String, Boolean) -> Unit)? = null
        var onUnavailable: ((String) -> Unit)? = null
        val setCalls = mutableListOf<Pair<String, Boolean>>()
        var throwOnSetTorch = false
        var unregistered = false

        override fun getCameraIds(): Array<String> = cameras.keys.toTypedArray()

        override fun getCameraFlashInfo(cameraId: String): SidekickService.CameraFlashInfo? =
            cameras[cameraId]

        override fun setTorchMode(cameraId: String, enabled: Boolean) {
            if (throwOnSetTorch) throw IllegalStateException("Camera in use")
            setCalls += cameraId to enabled
        }

        override fun registerCallback(
            onChanged: (cameraId: String, enabled: Boolean) -> Unit,
            onUnavailable: (cameraId: String) -> Unit,
        ): () -> Unit {
            this.onChanged = onChanged
            this.onUnavailable = onUnavailable
            return { unregistered = true }
        }
    }

    @Test
    fun selectsBackFlashCameraAndIgnoresFlashlessFallback() {
        val flashlessGateway = FakeTorchGateway(
            linkedMapOf(
                "0" to SidekickService.CameraFlashInfo(hasFlash = false, lensFacing = CameraCharacteristics.LENS_FACING_BACK),
                "1" to SidekickService.CameraFlashInfo(hasFlash = false, lensFacing = CameraCharacteristics.LENS_FACING_FRONT),
            ),
        )
        val noFlashController = SidekickService.FlashlightController(flashlessGateway)
        assertNull(noFlashController.torchCameraId)
        assertFalse(noFlashController.setTorch(true))
        assertTrue(flashlessGateway.setCalls.isEmpty())
        assertFalse(noFlashController.isTorchOn)

        val multiCamGateway = FakeTorchGateway(
            linkedMapOf(
                "1" to SidekickService.CameraFlashInfo(hasFlash = true, lensFacing = CameraCharacteristics.LENS_FACING_FRONT),
                "0" to SidekickService.CameraFlashInfo(hasFlash = true, lensFacing = CameraCharacteristics.LENS_FACING_BACK),
            ),
        )
        val multiController = SidekickService.FlashlightController(multiCamGateway)
        assertEquals("0", multiController.torchCameraId)
    }

    @Test
    fun torchCallbackIgnoresOtherCameraIds() {
        val gateway = FakeTorchGateway(
            linkedMapOf(
                "0" to SidekickService.CameraFlashInfo(hasFlash = true, lensFacing = CameraCharacteristics.LENS_FACING_BACK),
                "1" to SidekickService.CameraFlashInfo(hasFlash = true, lensFacing = CameraCharacteristics.LENS_FACING_FRONT),
            ),
        )
        val controller = SidekickService.FlashlightController(gateway)

        gateway.onChanged?.invoke("0", true)
        assertTrue(controller.isTorchOn)

        // Front camera or auxiliary lens reporting false must not clobber target torch state
        gateway.onChanged?.invoke("1", false)
        assertTrue(controller.isTorchOn)

        gateway.onUnavailable?.invoke("1")
        assertTrue(controller.isTorchOn)

        // Target camera becoming unavailable clears isTorchOn
        gateway.onUnavailable?.invoke("0")
        assertFalse(controller.isTorchOn)
    }

    @Test
    fun setTorchDoesNotMutateStateOptimisticallyBeforeCallback() {
        val gateway = FakeTorchGateway(
            linkedMapOf(
                "0" to SidekickService.CameraFlashInfo(hasFlash = true, lensFacing = CameraCharacteristics.LENS_FACING_BACK),
            ),
        )
        val controller = SidekickService.FlashlightController(gateway)

        assertTrue(controller.setTorch(true))
        assertEquals(listOf("0" to true), gateway.setCalls)
        // Must remain false until Android confirms via TorchCallback
        assertFalse(controller.isTorchOn)

        gateway.onChanged?.invoke("0", true)
        assertTrue(controller.isTorchOn)

        gateway.throwOnSetTorch = true
        assertNull(controller.toggleFlashlight())
        // Failed toggle must keep confirmed state untouched
        assertTrue(controller.isTorchOn)

        controller.unregister()
        assertTrue(gateway.unregistered)
    }

    @Test
    fun rapidDoubleToggleAlternatesPendingTargetBeforeCallback() {
        val gateway = FakeTorchGateway(
            linkedMapOf(
                "0" to SidekickService.CameraFlashInfo(hasFlash = true, lensFacing = CameraCharacteristics.LENS_FACING_BACK),
            ),
        )
        val controller = SidekickService.FlashlightController(gateway)

        assertEquals(true, controller.toggleFlashlight())
        assertEquals(false, controller.toggleFlashlight())
        assertEquals(listOf("0" to true, "0" to false), gateway.setCalls)
        assertFalse(controller.isTorchOn)

        gateway.onChanged?.invoke("0", true)
        assertTrue(controller.isTorchOn)
        gateway.onChanged?.invoke("0", false)
        assertFalse(controller.isTorchOn)
    }
}
