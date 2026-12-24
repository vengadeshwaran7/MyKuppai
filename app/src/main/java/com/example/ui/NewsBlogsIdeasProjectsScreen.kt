package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.SuperAppExtendedStore
import com.example.ui.i18n.lStr

private data class MediaEntry(val title: String, val source: String, val summary: String, val url: String)
private data class W2WIdea(val title: String, val input: String, val output: String, val startup: String)

private val ENV_NEWS = listOf(
    MediaEntry("UN Environment Newsroom", "UNEP • Global", "Latest global climate, plastics treaty, and biodiversity headlines.", "https://www.unep.org/news-and-stories"),
    MediaEntry("Mongabay India Environment", "Mongabay", "Deep field reporting on Tamil Nadu wetlands, forests, and waste innovation.", "https://india.mongabay.com/"),
    MediaEntry("Down To Earth — Waste & Climate", "CSE India", "Authoritative Indian environmental journalism on solid waste & policy.", "https://www.downtoearth.org.in/waste"),
    MediaEntry("The Guardian — Environment", "Global News", "Daily international updates on pollution, clean energy & climate summits.", "https://www.theguardian.com/uk/environment")
)

private val ENV_BLOGS = listOf(
    MediaEntry("The Better India — Sustainability", "Blog / Stories", "Grassroots Indian changemakers building zero-waste towns & startups.", "https://thebetterindia.com/category/sustainability/"),
    MediaEntry("Daily Dump Composting Blog", "Zero-Waste Blog", "Practical urban apartment composting guides for Indian kitchens.", "https://www.dailydump.org/blogs/news"),
    MediaEntry("Ellen MacArthur Foundation", "Circular Economy", "World-leading blogs on designing out waste & circular business models.", "https://www.ellenmacarthurfoundation.org/articles"),
    MediaEntry("Greenpeace India Stories", "Activism Blog", "Investigations into plastic pollution, air quality & clean energy.", "https://www.greenpeace.org/india/en/story/")
)

private val W2W_IDEAS = listOf(
    W2WIdea("Interlocking Plastic Paver Bricks", "Shredded MLP & HDPE waste + sand", "Durable footpath & school pavers", "₹1.5L–₹4L micro unit"),
    W2WIdea("Black Soldier Fly (BSF) Composting", "Market & hotel wet food waste", "High-protein poultry feed + frass fertilizer", "₹50k–₹2L shed"),
    W2WIdea("Used Cooking Oil → Biodiesel", "Restaurant used cooking oil", "Clean B20/B100 biodiesel & glycerin", "₹2L–₹8L batch unit"),
    W2WIdea("Banana Stem & Paddy Straw Paper", "Agri-residue stalks", "Handmade eco-carry bags & packaging trays", "₹80k–₹3L SHG unit"),
    W2WIdea("Spent Coffee Grounds → Mushrooms", "Café coffee grounds", "Oyster mushrooms + rich potting soil", "₹10k–₹40k home start"),
    W2WIdea("E-Waste Precious Metal Recovery", "Discarded PCBs & old chargers", "Certified copper, tin & gold recovery", "CPCB-licensed partner")
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun NewsBlogsIdeasProjectsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val openUrl = LocalInAppBrowser.current
    val state by SuperAppExtendedStore.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SuperAppExtendedStore.ensureLoaded(context) }

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var showCreateProject by remember { mutableStateOf(false) }
    val tabs = listOf("Global News", "Blogs", "W2W Ideas", "Projects")

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel)) }
                Text(lStr(R.string.media_ideas_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            }

            PrimaryScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
                tabs.forEachIndexed { idx, label ->
                    Tab(selected = activeTab == idx, onClick = { activeTab = idx }, text = { Text(label) })
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    0, 1 -> {
                        val list = if (activeTab == 0) ENV_NEWS else ENV_BLOGS
                        val icon = if (activeTab == 0) Icons.Rounded.Newspaper else Icons.Rounded.RssFeed
                        val accent = if (activeTab == 0) Color(0xFF0284C7) else Color(0xFF059669)
                        items(list, key = { it.title }) { item ->
                            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(icon, null, tint = accent)
                                        Text(item.source, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                                    }
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(item.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    OutlinedButton(onClick = { openUrl(item.url, item.title) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                        Text("Read Inside App Browser")
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        items(W2W_IDEAS, key = { it.title }) { idea ->
                            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.3f)), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Lightbulb, null, tint = Color(0xFFD97706))
                                        Text(idea.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Text("Input: ${idea.input}", style = MaterialTheme.typography.bodySmall)
                                    Text("Output: ${idea.output}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF059669), fontWeight = FontWeight.SemiBold)
                                    Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFD97706).copy(alpha = 0.12f)) {
                                        Text("Typical Setup: ${idea.startup}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        item {
                            Button(
                                onClick = { showCreateProject = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF104926)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                            ) {
                                Icon(Icons.Rounded.Add, null)
                                Spacer(Modifier.width(6.dp))
                                Text("Start New Community Eco Project")
                            }
                        }
                        items(state.projects, key = { it.id }) { p ->
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Public, null, tint = Color(0xFF059669))
                                        Text(p.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Text("${p.membersCount} joined", style = MaterialTheme.typography.labelSmall, color = Color(0xFF059669))
                                    }
                                    Text("${p.category} • ${p.location}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(p.summary, style = MaterialTheme.typography.bodySmall)
                                    Button(
                                        onClick = { SuperAppExtendedStore.toggleJoinProject(context, p.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = if (p.joined) Color(0xFF104926) else Color(0xFF059669)),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) { Text(if (p.joined) "Joined ✓ (Tap to leave)" else "Join Project") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateProject) {
        var title by remember { mutableStateOf("") }
        var loc by remember { mutableStateOf("") }
        var sum by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateProject = false },
            title = { Text("Create Eco Project", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Project Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("Ward / City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sum, onValueChange = { sum = it }, label = { Text("Goal & Summary") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    SuperAppExtendedStore.addProject(context, title.ifBlank { "Clean Ward Drive" }, "Waste-to-Wealth", loc.ifBlank { "Chennai" }, sum.ifBlank { "Community recycling initiative" })
                    showCreateProject = false
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text(lStr(R.string.action_save)) }
            },
            dismissButton = { TextButton(onClick = { showCreateProject = false }) { Text(lStr(R.string.action_cancel)) } }
        )
    }
}
