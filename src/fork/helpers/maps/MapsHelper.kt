package com.sersegmd.sergram.helpers.maps

import com.sersegmd.sergram.InuConfig
import org.telegram.messenger.IMapsProvider
import org.telegram.messenger.MessagesController

object MapsHelper {
    // sergram: probe osmdroid presence at runtime so trimming it degrades to Google Maps without crashing
    @JvmField
    val hasOsmdroid: Boolean = try {
        val loader = MapsHelper::class.java.classLoader
        // sergram: microG ships its own org.osmdroid.views.MapView in a system jar - only trust ours, and don't initialize it
        Class.forName("org.osmdroid.views.MapView", false, loader).classLoader === loader &&
            Class.forName("com.sersegmd.sergram.helpers.maps.osm.OsmdroidMapsProvider", false, loader).classLoader === loader
    } catch (e: Throwable) {
        false
    }

    @JvmStatic
    fun newOsmdroidProvider(): IMapsProvider =
        Class.forName("com.sersegmd.sergram.helpers.maps.osm.OsmdroidMapsProvider")
            .getDeclaredConstructor()
            .newInstance() as IMapsProvider

    @JvmStatic
    fun isHybridAvailable(): Boolean = InuConfig.MAP_PROVIDER.value != InuConfig.MapProviderItem.OSM_LITE

    @JvmStatic
    fun overrideMapProvider(stock: Int): Int = when (InuConfig.MAP_PREVIEW_PROVIDER.value) {
        InuConfig.MapPreviewProviderItem.DEFAULT -> stock
        InuConfig.MapPreviewProviderItem.TELEGRAM -> 2
        // sergram: 101 disambiguates manual Google override from server-pushed Google in syncMapProvider
        InuConfig.MapPreviewProviderItem.GOOGLE -> 101
        InuConfig.MapPreviewProviderItem.DISABLED -> -1
        else -> stock
    }

    fun syncMapProvider(messagesController: MessagesController) {
        messagesController.mapProvider = overrideMapProvider(messagesController.mainSettings.getInt("mapProvider", 0));
        if (messagesController.mapProvider == 101) {
            messagesController.mapKey = "AIzaSyA81BteNJiB2NZoAJzDV4A-dR4tAqWsYuU" // inherited google maps api key
        }
    }
}
