package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dataset
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CurrencyFormatter
import com.example.ui.AppShareSlice
import com.example.ui.HourlyCollection
import com.example.ui.PayChimeUiState
import com.example.ui.theme.JetBrainsMono
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
  uiState: PayChimeUiState,
  onLoadSampleDay: () -> Unit,
  onRunRushBurst: () -> Unit,
  onResetDemoData: () -> Unit,
  onGoToSoundbox: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item(key = "dash_header") {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.dashboard_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.dashboard_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (uiState.payments.isNotEmpty()) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(99.dp),
              ) {
                Text(
                  text =
                    stringResource(
                      R.string.all_time_summary,
                      CurrencyFormatter.formatInr(uiState.allTimeTotal),
                      uiState.payments.size,
                    ),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
              if (uiState.todayPayments.isNotEmpty()) {
                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  shape = RoundedCornerShape(99.dp),
                ) {
                  Text(
                    text = "Live ${uiState.liveTodayCount} • Demo ${uiState.demoTodayCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Demo Scenario Launcher Card
      item(key = "demo_launcher") {
        ElevatedCard(
          shape = RoundedCornerShape(20.dp),
          colors =
            CardDefaults.elevatedCardColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            ),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoGraph,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = stringResource(R.string.dashboard_demo_studio_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = onLoadSampleDay,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("load_sample_day_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Dataset,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.dashboard_load_sample))
              }

              FilledTonalButton(
                onClick = onRunRushBurst,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("rush_burst_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Bolt,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.dashboard_rush_burst))
              }

              if (uiState.payments.isNotEmpty()) {
                OutlinedButton(
                  onClick = onResetDemoData,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("reset_demo_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.size(6.dp))
                  Text(stringResource(R.string.dashboard_reset_demo))
                }
              }
            }
          }
        }
      }

      // 2x2 KPI Metric Grid
      item(key = "kpi_grid") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            KpiCard(
              title = stringResource(R.string.kpi_today_total),
              value = CurrencyFormatter.formatInr(uiState.todayTotal),
              icon = Icons.Rounded.Payments,
              highlight = true,
              modifier = Modifier.weight(1f),
            )
            KpiCard(
              title = stringResource(R.string.kpi_today_count),
              value = uiState.todayPayments.size.toString(),
              icon = Icons.Rounded.TrendingUp,
              highlight = false,
              modifier = Modifier.weight(1f),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            KpiCard(
              title = stringResource(R.string.kpi_avg_ticket),
              value = CurrencyFormatter.formatInr(uiState.averageToday),
              icon = null,
              highlight = false,
              modifier = Modifier.weight(1f),
            )
            KpiCard(
              title = stringResource(R.string.kpi_highest),
              value = CurrencyFormatter.formatInr(uiState.highestToday),
              icon = null,
              highlight = false,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Hourly Collection Bar Visualization
      item(key = "hourly_chart") {
        ElevatedCard(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = stringResource(R.string.dashboard_hourly_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              val peakHour = uiState.hourlyCollections.maxByOrNull { it.totalAmount }
              if (peakHour != null && peakHour.totalAmount > 0.0) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = RoundedCornerShape(99.dp),
                ) {
                  Text(
                    text = "Peak ${peakHour.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
            }

            if (uiState.hourlyCollections.isEmpty()) {
              EmptyVisualizationHint(onLoadSampleDay = onLoadSampleDay)
            } else {
              HourlyBarChart(hourly = uiState.hourlyCollections)
            }
          }
        }
      }

      // UPI App Breakdown Donut Visualization
      item(key = "app_breakdown_chart") {
        ElevatedCard(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text(
              text = stringResource(R.string.dashboard_app_share_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            if (uiState.appBreakdown.isEmpty()) {
              EmptyVisualizationHint(onLoadSampleDay = onLoadSampleDay)
            } else {
              AppShareDonutSection(
                slices = uiState.appBreakdown,
                totalToday = uiState.todayTotal,
              )
            }
          }
        }
      }

      item(key = "dash_footer_cta") {
        OutlinedButton(
          onClick = onGoToSoundbox,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("dash_open_soundbox_button"),
        ) {
          Text("Back to Live Soundbox Counter")
        }
      }
    }
  }
}

@Composable
private fun KpiCard(
  title: String,
  value: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector?,
  highlight: Boolean,
  modifier: Modifier = Modifier,
) {
  ElevatedCard(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.elevatedCardColors(
        containerColor =
          if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
      ),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelSmall,
          color =
            if (highlight) {
              MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (icon != null) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint =
              if (highlight) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      Text(
        text = value,
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleLarge,
        color = if (highlight) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun HourlyBarChart(hourly: List<HourlyCollection>) {
  var selectedIdx by remember(hourly.size) {
    mutableIntStateOf(
      hourly.indices.maxByOrNull { hourly[it].totalAmount } ?: 0,
    )
  }
  val maxVal = (hourly.maxOfOrNull { it.totalAmount } ?: 1.0).coerceAtLeast(1.0)
  val selected = hourly.getOrNull(selectedIdx)

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    if (selected != null) {
      Text(
        text = "${selected.label}: ${CurrencyFormatter.formatInr(selected.totalAmount)} (${selected.count} payments)",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontFamily = JetBrainsMono,
      )
    }

    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Row(
      modifier = Modifier.fillMaxWidth().height(150.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.Bottom,
    ) {
      hourly.forEachIndexed { idx, slot ->
        val fraction by
          animateFloatAsState(
            targetValue = (slot.totalAmount / maxVal).toFloat().coerceIn(0.04f, 1f),
            animationSpec = spring(),
            label = "bar_$idx",
          )
        val isSelected = idx == selectedIdx
        Column(
          modifier =
            Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .clickable { selectedIdx = idx }
              .padding(vertical = 2.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Bottom,
        ) {
          Box(
            modifier = Modifier.fillMaxWidth().height(116.dp),
            contentAlignment = Alignment.BottomCenter,
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val barWidth = size.width * 0.62f
              val left = (size.width - barWidth) / 2f
              drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = CornerRadius(10f, 10f),
              )
              val activeHeight = size.height * fraction
              val brush =
                if (isSelected) {
                  Brush.verticalGradient(listOf(barColor, barColor.copy(alpha = 0.78f)))
                } else {
                  Brush.verticalGradient(listOf(barColor.copy(alpha = 0.65f), barColor.copy(alpha = 0.45f)))
                }
              drawRoundRect(
                brush = brush,
                topLeft = Offset(left, size.height - activeHeight),
                size = Size(barWidth, activeHeight),
                cornerRadius = CornerRadius(10f, 10f),
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = slot.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color =
              if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun AppShareDonutSection(
  slices: List<AppShareSlice>,
  totalToday: Double,
) {
  val bgRingColor = MaterialTheme.colorScheme.surfaceVariant
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Box(
      modifier = Modifier.size(132.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.size(124.dp)) {
        val strokeWidth = 22.dp.toPx()
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
        val arcSize = Size(diameter, diameter)

        drawArc(
          color = bgRingColor,
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeWidth),
        )

        var startAngle = -90f
        slices.forEach { slice ->
          val sweep = (slice.percentage / 100f) * 360f
          val gap = if (slices.size > 1) 4f else 0f
          val actualSweep = (sweep - gap).coerceAtLeast(2f)
          drawArc(
            color = Color(slice.colorHex),
            startAngle = startAngle,
            sweepAngle = actualSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
          )
          startAngle += sweep
        }
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "${slices.size} apps",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = CurrencyFormatter.formatInr(totalToday),
          fontFamily = JetBrainsMono,
          fontWeight = FontWeight.Bold,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      slices.take(5).forEach { slice ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(Color(slice.colorHex)),
          )
          Text(
            text = slice.appName,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${slice.percentage.roundToInt()}%",
            fontFamily = JetBrainsMono,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = CurrencyFormatter.formatInr(slice.totalAmount),
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
private fun EmptyVisualizationHint(onLoadSampleDay: () -> Unit) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = stringResource(R.string.dashboard_empty_charts),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FilledTonalButton(
      onClick = onLoadSampleDay,
      modifier = Modifier.minimumInteractiveComponentSize(),
    ) {
      Text(stringResource(R.string.dashboard_load_sample))
    }
  }
}
