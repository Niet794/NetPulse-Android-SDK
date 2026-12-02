package com.netpulse.sdk
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class NetPulseActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                NetPulseScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetPulseScreen() {
    val logs by NetPulseRepository.logs.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var selectedLog by remember { mutableStateOf<NetworkLog?>(null) }

    val filters = listOf("All", "200 OK", "Failed", "Slow")

    val filteredLogs = remember(logs, searchQuery, selectedFilter) {
        logs.filter { log ->
            val matchesQuery = searchQuery.isBlank() ||
                    log.url.contains(searchQuery, ignoreCase = true) ||
                    log.method.contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (selectedFilter) {
                "200 OK" -> log.isSuccess
                "Failed" -> log.statusCode == null || !log.isSuccess
                "Slow" -> log.isSlow
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("NetPulse Inspector", fontWeight = FontWeight.Bold)
                        Text(
                            "${filteredLogs.size} of ${logs.size} requests",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                actions = {
                    if (logs.isNotEmpty()) {
                        TextButton(onClick = { NetPulseRepository.clearLogs() }) {
                            Text("Clear", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search endpoint or method...") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters, key = { it }) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredLogs.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (logs.isEmpty()) "No API calls captured yet.\nTrigger a request to inspect!"
                        else "No matching API logs found.",
                        color = Color.Gray
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(items = filteredLogs, key = { it.id }) { log ->
                        NetworkLogCard(
                            log = log,
                            onClick = { selectedLog = log }
                        )
                    }
                }
            }
        }

        selectedLog?.let { log ->
            ModalBottomSheet(
                onDismissRequest = { selectedLog = null }
            ) {
                LogDetailSheetContent(log = log)
            }
        }
    }
}

@Composable
fun NetworkLogCard(log: NetworkLog, onClick: () -> Unit) {
    val statusColor = when {
        log.statusCode == null || !log.isSuccess -> Color(0xFFD32F2F)
        log.isSlow -> Color(0xFFF57C00)
        else -> Color(0xFF2E7D32)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = statusColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${log.method} • ${log.statusCode ?: "FAILED"}",
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (log.isSlow) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "⚠ SLOW",
                            color = Color(0xFFF57C00),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                Text(
                    text = "${log.durationMs} ms • ${log.formattedTime}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = log.url,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            log.errorMessage?.let { error ->
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFEBEE), RoundedCornerShape(6.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = "Error: $error",
                        color = Color(0xFFC62828),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap to inspect headers & JSON payload →",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun LogDetailSheetContent(log: NetworkLog) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Request", "Response")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.85f)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${log.method} • ${log.statusCode ?: "FAILED"}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "NetPulse API Log")
                        putExtra(Intent.EXTRA_TEXT, log.toShareableReport())
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share API Log"))
                }
            ) {
                Text("Share Log")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    DetailSection("Endpoint URL", log.url)
                    DetailSection("HTTP Method", log.method)
                    DetailSection("Status Code", log.statusCode?.toString() ?: "Network Failure")
                    DetailSection("Response Latency", "${log.durationMs} ms")
                    DetailSection("Timestamp", log.formattedTime)
                    log.errorMessage?.let { DetailSection("Error Details", it) }
                }
                1 -> {
                    DetailSection("Request Headers", log.requestHeaders.ifEmpty { "No headers" })
                    DetailSection("Request Body", log.requestBody.ifEmpty { "Empty request body" })
                }
                2 -> {
                    DetailSection("Response Headers", log.responseHeaders.ifEmpty { "No headers" })
                    DetailSection("Response Body (JSON)", log.responseBody.ifEmpty { "Empty response body" })
                }
            }
        }
    }
}
@Composable
private fun DetailSection(title: String, content: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
    Spacer(modifier = Modifier.height(4.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
            .horizontalScroll(rememberScrollState())
            .padding(10.dp)
    ) {
        Text(
            text = content,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace
        )
    }
    Spacer(modifier = Modifier.height(12.dp))
}