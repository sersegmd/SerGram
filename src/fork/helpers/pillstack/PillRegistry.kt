package com.sersegmd.sergram.helpers.pillstack

import android.content.Context
import com.sersegmd.sergram.helpers.pillstack.pills.BasePill
import com.sersegmd.sergram.helpers.pillstack.custom.CustomPills
import org.telegram.messenger.LocaleController
import com.sersegmd.sergram.helpers.pillstack.pills.BatteryPill
import com.sersegmd.sergram.helpers.pillstack.pills.CachePill
import com.sersegmd.sergram.helpers.pillstack.pills.ClockPill
import com.sersegmd.sergram.helpers.pillstack.pills.DcPingPill
import com.sersegmd.sergram.helpers.pillstack.pills.GhostPill
import com.sersegmd.sergram.helpers.pillstack.pills.LastSeenPill
import com.sersegmd.sergram.helpers.pillstack.pills.NetSpeedPill
import com.sersegmd.sergram.helpers.pillstack.pills.ProxyPill
import com.sersegmd.sergram.helpers.pillstack.pills.RamPill
import com.sersegmd.sergram.helpers.pillstack.pills.StoragePill
import com.sersegmd.sergram.helpers.pillstack.pills.WeatherPill
import org.telegram.messenger.FileLog
import org.telegram.ui.ActionBar.Theme

// sergram: which pills exist (fixed types + dynamic rate instances) and how to build them.
object PillRegistry {

    fun interface PillCreator {
        fun create(context: Context, resourcesProvider: Theme.ResourcesProvider?): BasePill
    }

    class PillInfo(val id: Int, val iconRes: Int, val creator: PillCreator)

    private val registry = LinkedHashMap<Int, PillInfo>()

    init {
        register(PillInfo(PillType.CLOCK.id, PillType.CLOCK.iconRes) { c, r -> ClockPill(c, r) })
        register(PillInfo(PillType.WEATHER.id, PillType.WEATHER.iconRes) { c, r -> WeatherPill(c, r) })
        register(PillInfo(PillType.CACHE.id, PillType.CACHE.iconRes) { c, r -> CachePill(c, r) })
        register(PillInfo(PillType.PROXY.id, PillType.PROXY.iconRes) { c, r -> ProxyPill(c, r) })
        register(PillInfo(PillType.GHOST.id, PillType.GHOST.iconRes) { c, r -> GhostPill(c, r) })
        register(PillInfo(PillType.RAM.id, PillType.RAM.iconRes) { c, r -> RamPill(c, r) })
        register(PillInfo(PillType.NET_SPEED.id, PillType.NET_SPEED.iconRes) { c, r -> NetSpeedPill(c, r) })
        register(PillInfo(PillType.DC_PING.id, PillType.DC_PING.iconRes) { c, r -> DcPingPill(c, r) })
        register(PillInfo(PillType.BATTERY.id, PillType.BATTERY.iconRes) { c, r -> BatteryPill(c, r) })
        register(PillInfo(PillType.STORAGE.id, PillType.STORAGE.iconRes) { c, r -> StoragePill(c, r) })
        register(PillInfo(PillType.LAST_SEEN.id, PillType.LAST_SEEN.iconRes) { c, r -> LastSeenPill(c, r) })
    }

    fun register(info: PillInfo) {
        registry[info.id] = info
    }

    fun unregister(id: Int) {
        registry.remove(id)
    }

    // sergram: a bad pill throwing here must not take the rest of the row down with it.
    fun createPill(id: Int, context: Context, resourcesProvider: Theme.ResourcesProvider?): BasePill? {
        val info = registry[id] ?: return null
        return try {
            info.creator.create(context, resourcesProvider)
        } catch (e: Exception) {
            FileLog.e(e)
            null
        }
    }

    fun getIconRes(id: Int): Int? = registry[id]?.iconRes

    fun available(id: Int) = id in registry

    fun title(id: Int): String? {
        PillType.entries.firstOrNull { it.id == id }?.let { return LocaleController.getString(it.labelRes) }
        RateInstances.get(id)?.let { return RateInstances.getLabel(it).toString() }
        return CustomPills.get(id)?.name ?: PluginPills.title(id)
    }

    fun activePillIds(): List<Int> = PillStackLayout.getActivePills().filter(::available)
}
