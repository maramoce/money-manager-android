package com.camera.qrscanner.barcode.ui.intro

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.camera.qrscanner.barcode.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class Slide(@StringRes val title: Int, @StringRes val sub: Int, @DrawableRes val img: Int)

private val SLIDES = listOf(
    Slide(R.string.intro1, R.string.intro1Sub, R.drawable.intro1),
    Slide(R.string.intro2, R.string.intro2Sub, R.drawable.intro2),
    Slide(R.string.intro3, R.string.intro3Sub, R.drawable.intro3),
    Slide(R.string.intro4, R.string.intro4Sub, R.drawable.intro4),
)

// Không còn ad ở Intro (chính sách: chỉ 1 ad app tự hiển thị — native_more ở MoreScreen) — auto-advance
// dùng 1 mốc thời gian cố định cho mọi trang, không còn nhánh timeout riêng cho trang có ad.
private const val AUTO_NEXT_MS = 5_000L

@Composable
fun IntroScreen(
    onGoPermission: () -> Unit,
    onGoMain: () -> Unit,
) {
    val context = LocalContext.current
    val pager = rememberPagerState(pageCount = { SLIDES.size })
    val scope = rememberCoroutineScope()

    val page = pager.currentPage

    fun finish() {
        if (hasNoti(context)) onGoMain() else onGoPermission()
    }

    val onButtonClick: () -> Unit = {
        scope.launch {
            if (page < SLIDES.lastIndex) {
                pager.animateScrollToPage(page + 1)
            } else {
                finish()
            }
        }
    }

    // Auto-advance sau 1 mốc thời gian cố định — không còn phụ thuộc ad.
    LaunchedEffect(page) {
        delay(AUTO_NEXT_MS)
        onButtonClick()
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            HorizontalPager(
                state = pager,
                userScrollEnabled = false, // chỉ tiến bằng nút / auto (như bản mẫu)
                modifier = Modifier.weight(1f),
            ) { p ->
                val s = SLIDES[p]
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(s.img),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    )
                    Text(
                        stringResource(s.title),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                    Text(
                        stringResource(s.sub),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    )
                }
            }

            // Dots
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(SLIDES.size) { i ->
                    val active = i == page
                    Row(
                        Modifier
                            .padding(horizontal = 2.dp)
                            .size(width = if (active) 20.dp else 8.dp, height = 8.dp)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary else Color(0xFF9BC4FB),
                                CircleShape,
                            ),
                    ) {}
                }
            }

            Button(
                onClick = onButtonClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(52.dp),
            ) {
                Text(
                    stringResource(if (page != SLIDES.lastIndex) R.string.continue_str else R.string.start).uppercase(),
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

private fun hasNoti(context: Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled()
