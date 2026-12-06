package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PaymentEntity
import com.example.domain.CurrencyFormatter
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SoundboxChassisBorder
import com.example.ui.theme.SoundboxChassisBottom
import com.example.ui.theme.SoundboxChassisTop
import com.example.ui.theme.SoundboxGrilleBg
import com.example.ui.theme.SoundboxKnobBg
import com.example.ui.theme.SoundboxLcdBg
import com.example.ui.theme.SoundboxLcdBgDim
import com.example.ui.theme.SoundboxLcdInk
import com.example.ui.theme.SoundboxLedActive
import com.example.ui.theme.SoundboxLedMuted

@Composable
fun SoundboxHardwareCard(
  lastPayment: PaymentEntity?,
  todayTotal: Double,
  todayCount: Int,
  isMuted: Boolean,
  isSpeaking: Boolean,
  mediaVolumePercent: Int = 100,
  onReplayClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "soundbox_pulse")
  val pulseAlpha by
    infiniteTransition.animateFloat(
      initialValue = 1f,
      targetValue = 0.25f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "led_blink",
    )
  val grilleWave by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "grille_wave",
    )

  val ledBaseColor by
    animateColorAsState(
      targetValue = if (isMuted) SoundboxLedMuted else SoundboxLedActive,
      label = "led_color",
    )

  val replayInteraction = remember { MutableInteractionSource() }
  val isReplayPressed by replayInteraction.collectIsPressedAsState()
  val replayScale by
    animateFloatAsState(
      targetValue = if (isReplayPressed) 0.92f else 1f,
      animationSpec = spring(),
      label = "replay_scale",
    )

  val chassisBrush =
    Brush.verticalGradient(
      colors = listOf(SoundboxChassisTop, SoundboxChassisBottom),
    )
  val lcdBrush =
    Brush.linearGradient(
      colors = listOf(SoundboxLcdBg, SoundboxLcdBgDim),
    )

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(26.dp))
        .background(chassisBrush)
        .border(1.2.dp, SoundboxChassisBorder, RoundedCornerShape(26.dp))
        .padding(16.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
      // Backlit LCD Display
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(lcdBrush)
            .padding(horizontal = 16.dp, vertical = 14.dp),
      ) {
        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text =
                  when {
                    isSpeaking -> stringResource(R.string.status_announcing).uppercase()
                    isMuted -> stringResource(R.string.status_muted).uppercase()
                    else -> stringResource(R.string.lcd_last_payment)
                  },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = SoundboxLcdInk.copy(alpha = 0.78f),
                letterSpacing = 0.8.sp,
              )
              if (lastPayment != null) {
                Surface(
                  color = SoundboxLcdInk.copy(alpha = 0.12f),
                  shape = RoundedCornerShape(99.dp),
                ) {
                  Text(
                    text =
                      if (lastPayment.isSimulated) {
                        "${lastPayment.appName} • Demo"
                      } else {
                        lastPayment.appName
                      },
                    style = MaterialTheme.typography.labelSmall,
                    color = SoundboxLcdInk,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (!isMuted && mediaVolumePercent <= 20) {
                Surface(
                  color = SoundboxLedMuted.copy(alpha = 0.22f),
                  shape = RoundedCornerShape(99.dp),
                ) {
                  Text(
                    text = stringResource(R.string.low_volume_warning, mediaVolumePercent),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = SoundboxLcdInk,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                  )
                }
              }
              Box(
                modifier =
                  Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(ledBaseColor.copy(alpha = if (isSpeaking) pulseAlpha else 1f)),
              )
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = lastPayment?.let { CurrencyFormatter.formatInr(it.amount) } ?: "₹0",
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 42.sp,
            lineHeight = 48.sp,
            color = SoundboxLcdInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("soundbox_lcd_amount"),
          )

          Spacer(modifier = Modifier.height(2.dp))

          Text(
            text =
              if (lastPayment != null) {
                "${lastPayment.payerName}  •  ${CurrencyFormatter.formatTime(lastPayment.timestampMillis)}"
              } else {
                stringResource(R.string.lcd_waiting)
              },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = SoundboxLcdInk.copy(alpha = 0.84f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )

          Spacer(modifier = Modifier.height(10.dp))
          HorizontalDivider(color = SoundboxLcdInk.copy(alpha = 0.22f), thickness = 1.dp)
          Spacer(modifier = Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${stringResource(R.string.lcd_today)} ${CurrencyFormatter.formatInr(todayTotal)}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = SoundboxLcdInk,
            )
            Text(
              text = stringResource(R.string.lcd_payments_count, todayCount),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = SoundboxLcdInk.copy(alpha = 0.85f),
            )
          }
        }
      }

      // Speaker Grille + Physical Replay Knob
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        val accentColor = MaterialTheme.colorScheme.primary
        Box(
          modifier =
            Modifier
              .weight(1f)
              .height(64.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(SoundboxGrilleBg)
              .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
          Canvas(modifier = Modifier.matchParentSize()) {
            val rows = 4
            val cols = 14
            val xStep = size.width / (cols - 1).coerceAtLeast(1)
            val yStep = size.height / (rows - 1).coerceAtLeast(1)
            val centerX = size.width / 2f

            for (r in 0 until rows) {
              for (c in 0 until cols) {
                val x = c * xStep
                val y = r * yStep
                val distNorm = kotlin.math.abs(x - centerX) / (size.width / 2f)
                val waveHit =
                  if (isSpeaking) {
                    val delta = kotlin.math.abs(distNorm - grilleWave)
                    (1f - (delta * 2.5f)).coerceIn(0f, 1f)
                  } else {
                    0f
                  }
                val dotColor =
                  if (waveHit > 0.05f) {
                    Color(
                      red = 0.05f + accentColor.red * waveHit * 0.85f,
                      green = 0.08f + accentColor.green * waveHit * 0.9f,
                      blue = 0.09f + accentColor.blue * waveHit * 0.85f,
                      alpha = 1f,
                    )
                  } else {
                    Color(0xFF0A0F12)
                  }
                drawCircle(
                  color = dotColor,
                  radius = (2.7.dp.toPx() + waveHit * 0.9.dp.toPx()),
                  center = Offset(x, y),
                )
              }
            }
          }
        }

        val replayDesc = stringResource(R.string.action_replay)
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier
              .scale(replayScale)
              .size(60.dp)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(SoundboxKnobBg)
              .border(1.5.dp, SoundboxChassisBorder, CircleShape)
              .clickable(
                interactionSource = replayInteraction,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = onReplayClick,
              )
              .semantics { contentDescription = replayDesc }
              .testTag("replay_last_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Replay,
            contentDescription = null,
            tint = SoundboxLcdBg,
            modifier = Modifier.size(28.dp),
          )
        }
      }
    }
  }
}
