package com.s22u.highspeed5g

import android.graphics.drawable.Icon
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class HighSpeed5GTileService : TileService() {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val busy = AtomicBoolean(false)

    private val animFrames = intArrayOf(
        R.drawable.ic_5g_hs_1,
        R.drawable.ic_5g_hs_2,
        R.drawable.ic_5g_hs_3,
        R.drawable.ic_5g_hs_0
    )

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        if (!busy.compareAndSet(false, true)) return

        val tile = qsTile ?: run {
            busy.set(false)
            return
        }

        val targetN78 = tile.state != Tile.STATE_ACTIVE

        // Immediate optimistic One UI 8 accent update + touch animation
        applyTile(targetN78, animFrames[0])
        playTouchAnimation(targetN78)

        executor.execute {
            val ok = BandController.setPureN78(targetN78)
            val finalState = if (ok) targetN78 else BandController.isPureN78Active()
            mainHandler.postDelayed({
                applyTile(finalState, R.drawable.ic_5g_hs_0)
                busy.set(false)
            }, 320L)
        }
    }

    private fun syncTileState() {
        executor.execute {
            val active = BandController.isPureN78Active()
            mainHandler.post {
                applyTile(active, R.drawable.ic_5g_hs_0)
            }
        }
    }

    private fun playTouchAnimation(active: Boolean) {
        animFrames.forEachIndexed { index, resId ->
            if (index == 0) return@forEachIndexed
            mainHandler.postDelayed({
                applyTile(active, resId)
            }, index * 80L)
        }
    }

    private fun applyTile(active: Boolean, iconRes: Int) {
        val tile = qsTile ?: return
        tile.label = getString(R.string.tile_label)
        tile.subtitle = null
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.icon = Icon.createWithResource(this, iconRes)
        tile.updateTile()
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
