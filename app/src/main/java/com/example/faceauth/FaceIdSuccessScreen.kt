package com.example.faceauth

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun FaceIdSuccessScreen(
    onContinue: () -> Unit,
    onBackToCamera: () -> Unit
) {
    val view = LocalView.current

    var isUnlocked by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        view.performHapticFeedback(
            HapticFeedbackConstants.KEYBOARD_TAP
        )

        delay(1000)

        isUnlocked = true

        view.performHapticFeedback(
            HapticFeedbackConstants.CONFIRM
        )
    }

    val infiniteTransition = rememberInfiniteTransition(
        label = "faceScan"
    )

    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1100,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanProgress"
    )

    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 850,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val cardScale by animateFloatAsState(
        targetValue =
        if (isUnlocked) 1.05f else 1.0f,

        animationSpec =
        spring(
            dampingRatio =
            Spring.DampingRatioMediumBouncy,
            stiffness =
            Spring.StiffnessLow
        ),

        label = "cardScale"
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Color.Black.copy(alpha = 0.65f)
                )
        )

        Box(
            modifier = Modifier
                .scale(cardScale)
                .width(280.dp)
                .background(
                    Color(0xFF1C1C1E).copy(alpha = 0.96f),
                    RoundedCornerShape(36.dp)
                )
                .border(
                    1.dp,
                    Color.White.copy(alpha = 0.15f),
                    RoundedCornerShape(36.dp)
                )
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {

            Column(
                horizontalAlignment =
                Alignment.CenterHorizontally
            ) {

                Box(
                    modifier = Modifier.size(130.dp),
                    contentAlignment = Alignment.Center
                ) {

                    if (!isUnlocked) {

                        Canvas(
                            modifier = Modifier
                                .size(120.dp)
                                .scale(pulse)
                        ) {
                            drawCircle(
                                color = Color.White.copy(
                                    alpha = 0.08f
                                ),
                                style = Stroke(
                                    width = 2.dp.toPx()
                                )
                            )

                            drawArc(
                                color = Color.White,
                                startAngle = -90f,
                                sweepAngle = 100f +
                                        (scanProgress * 80f),
                                useCenter = false,
                                style = Stroke(
                                    width = 3.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            )

                            drawArc(
                                color = Color.White.copy(
                                    alpha = 0.25f
                                ),
                                startAngle = 100f,
                                sweepAngle = 160f,
                                useCenter = false,
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            )
                        }

                        Canvas(
                            modifier = Modifier
                                .size(78.dp)
                        ) {

                            val w = size.width
                            val h = size.height

                            val faceColor =
                                Color.White.copy(
                                    alpha = 0.9f
                                )

                            drawCircle(
                                color = faceColor,
                                radius = w * 0.30f,
                                center = center.copy(
                                    y = h * 0.30f
                                ),
                                style = Stroke(
                                    width = 2.5.dp.toPx()
                                )
                            )

                            drawArc(
                                color = faceColor,
                                startAngle = 200f,
                                sweepAngle = 140f,
                                useCenter = false,
                                style = Stroke(
                                    width = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            )

                            drawLine(
                                color = Color.White.copy(
                                    alpha = 0.75f
                                ),
                                start = androidx.compose.ui.geometry.Offset(
                                    10.dp.toPx(),
                                    h * scanProgress
                                ),
                                end = androidx.compose.ui.geometry.Offset(
                                    w - 10.dp.toPx(),
                                    h * scanProgress
                                ),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                    } else {

                        Canvas(
                            modifier = Modifier.size(92.dp)
                        ) {

                            drawCircle(
                                color = Color(0xFF34C759)
                                    .copy(alpha = 0.18f),
                                style = Stroke(
                                    width = 3.dp.toPx()
                                )
                            )

                            drawCircle(
                                color = Color(0xFF34C759),
                                radius = size.minDimension *
                                        0.34f
                            )

                            val checkPath =
                                androidx.compose.ui.graphics.Path().apply {
                                    moveTo(
                                        size.width * 0.30f,
                                        size.height * 0.52f
                                    )
                                    lineTo(
                                        size.width * 0.45f,
                                        size.height * 0.67f
                                    )
                                    lineTo(
                                        size.width * 0.72f,
                                        size.height * 0.36f
                                    )
                                }

                            drawPath(
                                path = checkPath,
                                color = Color.White,
                                style = Stroke(
                                    width = 4.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = androidx.compose.ui.graphics.StrokeJoin.Round
                                )
                            )
                        }
                    }
                }

                Spacer(
                    modifier = Modifier.height(18.dp)
                )

                Text(
                    text =
                    if (isUnlocked)
                        "Face ID"
                    else
                        "Verifying...",

                    fontSize = 19.sp,

                    fontWeight =
                    FontWeight.SemiBold,

                    color = Color.White
                )

                Spacer(
                    modifier = Modifier.height(5.dp)
                )

                Text(
                    text =
                    if (isUnlocked)
                        "Authenticated"
                    else
                        "Scanning your face",

                    fontSize = 13.sp,

                    color =
                    Color.White.copy(alpha = 0.55f)
                )

                if (isUnlocked) {

                    Spacer(
                        modifier = Modifier.height(24.dp)
                    )

                    Button(
                        onClick = onContinue,
                        shape =
                        RoundedCornerShape(14.dp),
                        modifier =
                        Modifier.width(190.dp)
                    ) {
                        Text(
                            text = "Continue to App",
                            fontSize = 14.sp,
                            fontWeight =
                            FontWeight.SemiBold
                        )
                    }

                    Spacer(
                        modifier = Modifier.height(6.dp)
                    )

                    androidx.compose.material3.TextButton(
                        onClick = onBackToCamera
                    ) {
                        Text(
                            text = "Back to Camera",
                            fontSize = 13.sp,
                            color =
                            Color.White.copy(
                                alpha = 0.6f
                            )
                        )
                    }
                }
            }
        }
    }
}