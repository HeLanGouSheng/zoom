package net.neet.zoom.ui.energy

import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import net.neet.zoom.core.bt.PileState
import net.neet.zoom.core.designsystem.component.ZoomCard
import net.neet.zoom.core.designsystem.component.ZoomListRow
import net.neet.zoom.core.designsystem.component.ZoomPageHeader
import net.neet.zoom.core.designsystem.component.ZoomSection
import net.neet.zoom.core.designsystem.component.ZoomSwitch
import net.neet.zoom.core.designsystem.component.zoomChip
import net.neet.zoom.core.designsystem.component.zoomPanePadding
import net.neet.zoom.core.designsystem.icon.ZoomIcons
import net.neet.zoom.core.designsystem.theme.ZoomTheme
import net.neet.zoom.core.designsystem.theme.ZoomType
import net.neet.zoom.core.designsystem.theme.num
import net.neet.zoom.core.model.CarFeatures
import net.neet.zoom.core.model.ChargePlan
import net.neet.zoom.core.model.VehicleHealth
import net.neet.zoom.core.model.VehicleSnapshot
import net.neet.zoom.core.model.formatHeatStopTime
import net.neet.zoom.core.model.heatTimeAfterMinutes
import net.neet.zoom.core.model.km1
import net.neet.zoom.core.model.parseHm

@Composable
fun EnergyScreen(
    vehicle: VehicleSnapshot,
    features: CarFeatures = CarFeatures.Empty,
    pile: PileState = PileState(),
    onTrips: () -> Unit,
    onReport: () -> Unit,
    onToggleChargeReserve: () -> Unit,
    onSaveChargeWindow: (startHm: String, stopHm: String, untilFull: Boolean) -> Unit,
    onToggleBatteryHeat: () -> Unit,
    onSaveHeatTime: (String) -> Unit,
    onUnlockGun: () -> Unit = {},
    plan: ChargePlan = ChargePlan(),
    onSavePlan: (ChargePlan) -> Unit = {},
    tripCount: Int = 0,
    tripKm: Double = 0.0,
    onPilePin: (String) -> Unit = {},
    onPileRemember: () -> Unit = {},
    onPileScan: () -> Unit = {},
    onPilePair: (String) -> Unit = {},
) {
    val c = ZoomTheme.colors
    val context = LocalContext.current
    val st = vehicle.chargeLabel
    val power = formatMetric(vehicle.chargePower, "kW")
    val remain = vehicle.remainChargeTime.ifBlank { "—" }
    val pack = vehicle.health.pack
    val batteryHeatSub = buildString {
        if (pack != null && pack.tempSpread >= 0) {
            val tag = pack.tempStatus.takeIf { it.isNotBlank() }?.let { "（$it）" }.orEmpty()
            append("当前电芯 ${pack.tempMin}~${pack.tempMax}℃$tag · ")
        }
        append("按出发时刻预约预热；距出发 ≤ 20 分钟自动顺延次日，用完如未自动关闭可手动关闭")
    }
    val heatTimeText = formatHeatStopTime(vehicle.batteryHeatStopTime, vehicle.batteryHeatHm)
        .ifBlank { if (vehicle.batteryHeatSynced) "未设置" else "未同步" }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = zoomPanePadding()) {
        item {
            ZoomPageHeader(
                "能量",
                if (vehicle.hasFuel) "$st · 综合 ${vehicle.totalRangeMile} km" else "$st · 续航 ${vehicle.remainedPowerMile} km",
            )
        }
        item {
            ZoomCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(126.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(126.dp)) {
                            val stroke = Stroke(11.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(c.card2, 53.dp.toPx(), style = stroke)
                            drawArc(
                                color = c.live,
                                startAngle = -90f,
                                sweepAngle = 360f * vehicle.socDsp / 100f,
                                useCenter = false,
                                style = stroke,
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            BasicText("${vehicle.socDsp}%", style = ZoomType.title1.num().copy(color = c.text, fontWeight = FontWeight.SemiBold))
                            BasicText(st, style = ZoomType.caption.copy(color = c.text2))
                        }
                    }
                    Spacer(Modifier.size(20.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Metric("充电功率", if (vehicle.charging) power else "—")
                        Metric("预计充满", if (vehicle.charging) remain else "—")
                        Column {
                            BasicText("充电枪", style = ZoomType.caption.copy(color = c.text2))
                            BasicText(if (vehicle.gunConnected) "已连接" else "未连接", style = ZoomType.body.copy(color = c.text, fontWeight = FontWeight.SemiBold))
                        }
                    }
                }
                if (vehicle.hasFuel) {
                    Spacer(Modifier.height(14.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.weight(1f)) { Metric("纯电续航", "${vehicle.remainedPowerMile} km") }
                        Box(Modifier.weight(1f)) { Metric("燃油续航", "${vehicle.remainedOilMile} km") }
                        Box(Modifier.weight(1f)) { Metric("剩余油量", vehicle.fuelPercent?.let { "$it%" } ?: "—") }
                    }
                }
            }
        }
        if (pack != null) {
            item { ZoomSection("电池状况") }
            item { PackCard(vehicle.health) }
        }
        item {
            Spacer(Modifier.height(12.dp))
            ZoomCard(padding = PaddingValues(16.dp, 12.dp, 16.dp, 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        BasicText("电池预热", style = ZoomType.body.copy(color = c.text, fontWeight = FontWeight.SemiBold))
                        Spacer(Modifier.height(4.dp))
                        BasicText(
                            batteryHeatSub,
                            style = ZoomType.caption.copy(color = c.text3),
                        )
                    }
                    Spacer(Modifier.size(12.dp))
                    ZoomSwitch(
                        vehicle.batteryHeatOn,
                        onToggle = {
                            if (!vehicle.batteryHeatOn && vehicle.batteryHeatHm.isBlank()) {
                                pickTime(context, heatTimeAfterMinutes(30), c.isDark, onSaveHeatTime)
                            } else {
                                onToggleBatteryHeat()
                            }
                        },
                    )
                }
                ZoomListRow(
                    "出发时刻",
                    divider = false,
                    trailing = { TimeChip(heatTimeText) },
                    onClick = {
                        pickTime(context, vehicle.batteryHeatHm.ifBlank { heatTimeAfterMinutes(30) }, c.isDark, onSaveHeatTime)
                    },
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                ) {
                    listOf(
                        "30 分钟后出发" to 30,
                        "1 小时后出发" to 60,
                    ).forEach { (label, mins) ->
                        Box(
                            Modifier
                                .zoomChip(c)
                                .clickable { onSaveHeatTime(heatTimeAfterMinutes(mins)) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            BasicText(
                                label,
                                style = ZoomType.subhead.copy(
                                    color = c.text,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )
                        }
                    }
                }
            }
        }
        item { ZoomSection("数据") }
        item {
            ZoomCard(padding = PaddingValues(12.dp)) {
                ZoomListRow(
                    "行程记录",
                    if (tripCount > 0) "$tripCount 段 · 共 ${tripKm.km1()} km" else "还没有采样到行程",
                    ZoomIcons.Route,
                    divider = false,
                    onClick = onTrips,
                )
                ZoomListRow(
                    "用车月报",
                    if (tripCount > 0) "按月汇总里程与电耗" else "有行程后自动汇总",
                    ZoomIcons.Chart,
                    onClick = onReport,
                )
            }
        }
    }
}

/**
 * 电池组读数，来自车况 `car/data`。
 *
 * `qy-cell-manage` 系列接口（快慢充占比、省钱减排、SOC 区间、电池诊断）
 * 在当前网关全部 404，所以这里不摆服务端统计，只贴车自己上报的量。
 */
@Composable
private fun PackCard(health: VehicleHealth) {
    val c = ZoomTheme.colors
    val p = health.pack ?: return
    ZoomCard(padding = PaddingValues(16.dp, 14.dp, 16.dp, 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText("动力电池", style = ZoomType.body.copy(color = c.text, fontWeight = FontWeight.SemiBold))
                Spacer(Modifier.height(4.dp))
                BasicText(health.summary, style = ZoomType.subhead.copy(color = if (health.allClear) c.text2 else c.alert))
            }
        }
        listOfNotNull(
            p.cellSpreadMv.takeIf { it >= 0 }?.let { "单体压差" to "$it mV" },
            p.tempSpread.takeIf { it >= 0 }?.let {
                val tag = p.tempStatus.takeIf { s -> s.isNotBlank() }?.let { s -> " · $s" }.orEmpty()
                "电芯温度" to "${p.tempMin}~${p.tempMax}℃（差 ${it}℃$tag）"
            },
            p.insulationKohm.takeIf { it > 0 }?.let { "绝缘电阻" to "$it kΩ" },
            p.totalVolt.takeIf { it > 0.0 }?.let { "总电压" to "$it V" },
            p.auxVolt.takeIf { it > 0.0 }?.let { "低压蓄电池" to "$it V" },
        ).forEach { (label, value) ->
            Spacer(Modifier.height(11.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(label, Modifier.weight(1f), style = ZoomType.subhead.copy(color = c.text2))
                BasicText(value, style = ZoomType.subhead.copy(color = c.text, fontWeight = FontWeight.Medium))
            }
        }
        if (p.tempSpread >= 0) {
            Spacer(Modifier.height(10.dp))
            BasicText(
                "参考：理想电芯温度 15~35℃，静置温差 ≤ 5℃",
                style = ZoomType.caption.copy(color = c.text3),
            )
        }
    }
}

@Composable
private fun TimeChip(text: String) {
    val c = ZoomTheme.colors
    Box(
        Modifier
            .clip(RoundedCornerShape(ZoomTheme.dimens.rXs))
            .background(c.card2)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        BasicText(text, style = ZoomType.subhead.copy(color = c.text, fontWeight = FontWeight.Medium))
    }
}

/** Activity 主题固定深色，light 模式下得显式给系统时间选择器换个亮色 dialog 主题。 */
private fun pickTime(context: Context, hm: String, dark: Boolean, onPicked: (String) -> Unit) {
    val (h, m) = parseHm(hm)
    val theme = if (dark) {
        android.R.style.Theme_Material_Dialog_Alert
    } else {
        android.R.style.Theme_Material_Light_Dialog_Alert
    }
    TimePickerDialog(context, theme, { _, hour, minute ->
        onPicked("%02d:%02d".format(hour, minute))
    }, h, m, true).show()
}

private fun formatMetric(raw: String, unit: String): String {
    val t = raw.trim()
    if (t.isBlank() || t == "0" || t == "0.0") return "—"
    return if (t.contains(unit, ignoreCase = true)) t else "$t $unit"
}

@Composable
private fun Metric(k: String, v: String) {
    val c = ZoomTheme.colors
    Column {
        BasicText(k, style = ZoomType.caption.copy(color = c.text2))
        BasicText(v, style = ZoomType.headline.copy(color = c.text))
    }
}
