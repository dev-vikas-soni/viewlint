package com.viewlint.runtime.visual.importer

/** Imports explicitly mapped Paparazzi PNG outputs without depending on Paparazzi internals. */
class PaparazziScreenshotAdapter : ManifestScreenshotAdapter(ScreenshotProducer.PAPARAZZI)

/** Imports explicitly mapped Roborazzi PNG outputs without depending on Roborazzi internals. */
class RoborazziScreenshotAdapter : ManifestScreenshotAdapter(ScreenshotProducer.ROBORAZZI)

object ScreenshotProducerAdapters {
    fun forProducer(producer: ScreenshotProducer): ScreenshotProducerAdapter =
        when (producer) {
            ScreenshotProducer.PAPARAZZI -> PaparazziScreenshotAdapter()
            ScreenshotProducer.ROBORAZZI -> RoborazziScreenshotAdapter()
        }
}
