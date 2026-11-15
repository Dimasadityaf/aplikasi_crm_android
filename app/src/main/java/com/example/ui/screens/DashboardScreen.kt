package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CompanyEntity
import com.example.data.model.CustomerType
import com.example.ui.components.NavTab
import com.example.ui.theme.*
import com.example.ui.viewmodel.CrmViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DashboardScreen(
    viewModel: CrmViewModel,
    onNavigateTab: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val companies by viewModel.filteredCompanies.collectAsState()
    val allCompaniesList by viewModel.allCompanies.collectAsState()
    val kpi by viewModel.kpiSummary.collectAsState()
    val selectedCalendarDate by viewModel.selectedCalendarDate.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 100.dp)
    ) {
        // 1. Top Header: Avatar + "Hello, Sandra" + "CRM Niaga" + Search Icon
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Profile Avatar
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MockupKpiYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "👩‍💼",
                            fontSize = 24.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Selamat Datang",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            ),
                            color = MockupTextDark
                        )
                        Text(
                            text = "CRM Niaga",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            color = MockupTextSecondary
                        )
                    }
                }

                // Search circular button
                Surface(
                    modifier = Modifier
                        .size(42.dp)
                        .clickable { onNavigateTab(NavTab.DATA) }
                        .testTag("dashboard_search_button"),
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, MockupPillBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Cari Data",
                            tint = MockupTextDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 2. Hero Card: Lavender Background + 3D Clay Shapes + Avatars
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .testTag("hero_banner_card"),
                shape = RoundedCornerShape(26.dp),
                color = MockupHeroLavender
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, top = 20.dp, bottom = 20.dp, end = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "CRM Niaga",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            ),
                            color = MockupHeroText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Kelola hubungan pelangganmu dengan mudah!",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            ),
                            color = MockupHeroSubtitle
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        // Real Company Count Pill
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MockupNavyPill
                        ) {
                            Text(
                                text = "${allCompaniesList.size} PT Terdaftar",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // 3D Clay Abstract Artwork
                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .height(115.dp)
                            .clip(RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_clay),
                            contentDescription = "3D Clay Artwork",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        // 4. Mini Bar Kalender Mingguan (Date Strip Selector)
        item {
            WeeklyCalendarMockupStrip(
                selectedDate = selectedCalendarDate,
                onSelectDate = { date ->
                    viewModel.selectedCalendarDate.value = if (viewModel.selectedCalendarDate.value == date) null else date
                }
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        // 5. "KPI" Header
        item {
            Text(
                text = "KPI",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                ),
                color = MockupTextDark,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        // 6. 4 KPI Cards (2x2 Grid)
        item {
            KpiMockupGrid(kpi = kpi)
            Spacer(modifier = Modifier.height(16.dp))
        }

        // 7. "Data Terbaru" Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Data Terbaru",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = MockupTextDark
                )

                Text(
                    text = "Lihat Semua",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = MockupTextSecondary,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier.clickable { onNavigateTab(NavTab.DATA) }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // 8. List Items of Data Terbaru
        if (companies.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MockupWhitePill,
                    border = BorderStroke(1.dp, MockupPillBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Belum ada data perusahaan",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MockupTextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ketuk menu Tambah di bawah untuk mencatat calon customer atau customer baru.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MockupTextSecondary
                        )
                    }
                }
            }
        } else {
            items(companies.take(5), key = { it.id }) { company ->
                DataTerbaruItem(
                    company = company,
                    onClick = { viewModel.openEditForm(company) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun WeeklyCalendarMockupStrip(
    selectedDate: Long?,
    onSelectDate: (Long) -> Unit
) {
    val calendar = Calendar.getInstance()
    calendar.firstDayOfWeek = Calendar.SUNDAY
    calendar.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)

    val days = remember {
        val list = mutableListOf<CalendarDayInfo>()
        val dayFormat = SimpleDateFormat("EEE", Locale.ENGLISH)
        for (i in 0..6) {
            val millis = calendar.timeInMillis
            val dayName = dayFormat.format(calendar.time) // Sun, Mon, etc.
            val dayNumber = calendar.get(Calendar.DAY_OF_MONTH)
            list.add(CalendarDayInfo(millis, dayName, dayNumber))
            calendar.add(Calendar.DAY_OF_MONTH, 1)
        }
        list
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MockupWhitePill,
        border = BorderStroke(1.dp, MockupPillBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val todayMillis = remember { System.currentTimeMillis() }
            days.forEach { day ->
                val isSelected = selectedDate != null && isSameDay(day.timestamp, selectedDate)
                val isToday = isSameDay(day.timestamp, todayMillis)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onSelectDate(day.timestamp) }
                ) {
                    // Small dot above today or active day
                    if (isSelected || isToday) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color.Black else MockupTextMuted)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Spacer(modifier = Modifier.height(3.dp))

                    if (isSelected) {
                        // Dark Black Pill Container for selected day
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black,
                            modifier = Modifier.width(36.dp).height(48.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = day.dayName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                                Text(
                                    text = "${day.dayNumber}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    } else {
                        // Inactive day
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(36.dp).padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = day.dayName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                color = MockupTextMuted
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${day.dayNumber}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MockupTextDark
                            )
                        }
                    }
                }
            }
        }
    }
}

data class CalendarDayInfo(
    val timestamp: Long,
    val dayName: String,
    val dayNumber: Int
)

private fun isSameDay(t1: Long, t2: Long): Boolean {
    val c1 = Calendar.getInstance().apply { timeInMillis = t1 }
    val c2 = Calendar.getInstance().apply { timeInMillis = t2 }
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}

@Composable
fun KpiMockupGrid(kpi: com.example.ui.viewmodel.CrmKpiSummary) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Perusahaan (Yellow)
            KpiMockupCard(
                value = "${kpi.totalCompanies}",
                label = "Perusahaan",
                bgColor = MockupKpiYellow,
                illustrationEmoji = "🌪️",
                modifier = Modifier.weight(1f)
            )

            // 2. Calon (Blue)
            KpiMockupCard(
                value = "${kpi.calonCustomerCount}",
                label = "Calon",
                bgColor = MockupKpiBlue,
                illustrationEmoji = "🧊",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 3. Aktif (Pink)
            KpiMockupCard(
                value = "${kpi.customerAktifCount}",
                label = "Aktif",
                bgColor = MockupKpiPink,
                illustrationEmoji = "🧲",
                modifier = Modifier.weight(1f)
            )

            // 4. Progres (Mint)
            KpiMockupCard(
                value = "${kpi.averageProgress}%",
                label = "Progres",
                bgColor = MockupKpiMint,
                illustrationEmoji = "🍩",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun KpiMockupCard(
    value: String,
    label: String,
    bgColor: Color,
    illustrationEmoji: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(104.dp),
        shape = RoundedCornerShape(22.dp),
        color = bgColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp
                    ),
                    color = MockupKpiNumberText
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MockupKpiLabelText
                )
            }

            // 3D Miniature Clay Symbol representation
            Text(
                text = illustrationEmoji,
                fontSize = 32.sp
            )
        }
    }
}

@Composable
fun DataTerbaruItem(
    company: CompanyEntity,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MockupWhitePill,
        border = BorderStroke(1.dp, MockupPillBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Circular profile avatar
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MockupKpiPink),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = company.name.take(1),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MockupTextDark
                        )
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = company.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = MockupTextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (company.picName.isNotBlank()) "PIC: ${company.picName}" else company.industry,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            color = MockupTextSecondary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Stage pill: Solid navy pill with white text
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MockupNavyPill
            ) {
                Text(
                    text = company.stage.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
