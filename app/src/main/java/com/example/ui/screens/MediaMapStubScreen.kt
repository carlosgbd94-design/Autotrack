package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView

@Composable
fun MediaMapStubScreen(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { context ->
                // OsmDroid configuration requires setting a user agent
                Configuration.getInstance().userAgentValue = context.packageName
                
                MapView(context).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    
                    controller.apply {
                        setZoom(14.0)
                        setCenter(GeoPoint(19.4326, -99.1332)) // Default coordinates: CDMX
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { mapView ->
                // OsmDroid updates could go here
            }
        )
    }
}
