package com.example.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.SwachhAiEngine
import com.example.model.SwachhWikiCatalog
import com.example.model.WikiArticle
import com.example.model.WikiCategory
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.lStr
import com.example.ui.theme.StreamCompostColor
import com.example.ui.theme.StreamEwasteColor
import com.example.ui.theme.StreamHazardColor
import com.example.ui.theme.StreamRecyclingColor
import kotlinx.coroutines.launch

private const val WIKI_PREFS_NAME = "nammakuppai_swachh_wiki"
private const val WIKI_BOOKMARKS_KEY = "bookmarked_ids"

private fun loadWikiBookmarks(context: Context): Set<String> {
    val prefs = context.getSharedPreferences(WIKI_PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getStringSet(WIKI_BOOKMARKS_KEY, emptySet())?.toSet().orEmpty()
}

private fun saveWikiBookmarks(context: Context, ids: Set<String>) {
    val prefs = context.getSharedPreferences(WIKI_PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putStringSet(WIKI_BOOKMARKS_KEY, ids).apply()
}

@Composable
fun SwachhWikiScreen(
    completedQuizIds: Set<String>,
    onAwardQuizPoints: (topicId: String, topicTitle: String, onResult: (Boolean) -> Unit) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val langCode = language.code
    val scope = rememberCoroutineScope()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(WikiCategory.ALL) }
    var expandedArticleId by rememberSaveable { mutableStateOf("india_swm_2026") }
    var bookmarkedIds by remember { mutableStateOf(loadWikiBookmarks(context)) }
    var localCompletedIds by remember { mutableStateOf(emptySet<String>()) }

    val aiSummaries = remember { mutableStateMapOf<String, String>() }
    val aiLoadingMap = remember { mutableStateMapOf<String, Boolean>() }

    val allCompletedIds = remember(completedQuizIds, localCompletedIds) {
        completedQuizIds + localCompletedIds
    }

    val filteredArticles = remember(selectedCategory, searchQuery, bookmarkedIds, langCode) {
        val q = searchQuery.trim().lowercase()
        SwachhWikiCatalog.allArticles.filter { article ->
            val categoryMatch = when (selectedCategory) {
                WikiCategory.ALL -> true
                WikiCategory.BOOKMARKS -> article.id in bookmarkedIds
                else -> article.category == selectedCategory
            }
            val queryMatch = q.isEmpty() ||
                article.title.get(langCode).lowercase().contains(q) ||
                article.summary.get(langCode).lowercase().contains(q) ||
                article.badge.get(langCode).lowercase().contains(q) ||
                article.searchKeywords.lowercase().contains(q) ||
                article.sections.any { it.get(langCode).lowercase().contains(q) }
            categoryMatch && queryMatch
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            // Clean Wikipedia-style Top Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("wiki_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = lStr(R.string.action_back)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lStr(R.string.wiki_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = lStr(R.string.wiki_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Quiz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "+${allCompletedIds.size * 10}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = lStr(R.string.wiki_search_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = lStr(R.string.action_cancel))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .testTag("wiki_search_input")
                    )

                    // Category / Table of Contents Pills
                    val categories = listOf(
                        WikiCategory.ALL to lStr(R.string.wiki_cat_all),
                        WikiCategory.CIRCULAR_ECONOMY to lStr(R.string.wiki_cat_circular),
                        WikiCategory.UN_SDGS to lStr(R.string.wiki_cat_sdgs),
                        WikiCategory.GLOBAL_CONVENTIONS to lStr(R.string.wiki_cat_conventions),
                        WikiCategory.INDIA_RULES to lStr(R.string.wiki_cat_india_rules),
                        WikiCategory.BOOKMARKS to "${lStr(R.string.wiki_cat_saved)} (${bookmarkedIds.size})"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(categories, key = { it.first.id }) { (cat, label) ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(label, maxLines = 1, softWrap = false) },
                                leadingIcon = if (cat == WikiCategory.BOOKMARKS) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Bookmark,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("wiki_cat_${cat.id}")
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Visual Linear vs Circular Flow Diagram
                if (searchQuery.isBlank() && (selectedCategory == WikiCategory.ALL || selectedCategory == WikiCategory.CIRCULAR_ECONOMY)) {
                    item(key = "circular_flow_diagram") {
                        LinearVsCircularDiagramCard()
                    }
                }

                if (filteredArticles.isEmpty()) {
                    item(key = "wiki_empty") {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = if (selectedCategory == WikiCategory.BOOKMARKS) {
                                        lStr(R.string.wiki_empty_bookmarks)
                                    } else {
                                        lStr(R.string.wiki_empty_search)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filteredArticles, key = { it.id }) { article ->
                        val isExpanded = expandedArticleId == article.id || searchQuery.isNotBlank()
                        val isBookmarked = article.id in bookmarkedIds
                        val isQuizCompleted = article.id in allCompletedIds
                        WikiArticleAccordionCard(
                            article = article,
                            langCode = langCode,
                            isExpanded = isExpanded,
                            isBookmarked = isBookmarked,
                            isQuizCompleted = isQuizCompleted,
                            aiSummary = aiSummaries[article.id],
                            isAiLoading = aiLoadingMap[article.id] == true,
                            onToggleExpand = {
                                expandedArticleId = if (expandedArticleId == article.id) "" else article.id
                            },
                            onToggleBookmark = {
                                val next = if (isBookmarked) bookmarkedIds - article.id else bookmarkedIds + article.id
                                bookmarkedIds = next
                                saveWikiBookmarks(context, next)
                            },
                            onExplainSimplyAi = {
                                if (aiLoadingMap[article.id] == true) return@WikiArticleAccordionCard
                                aiLoadingMap[article.id] = true
                                scope.launch {
                                    val combined = buildString {
                                        append(article.summary.get(langCode))
                                        append(" ")
                                        article.sections.forEach { append(it.get(langCode)).append(" ") }
                                    }
                                    val summary = SwachhAiEngine.explainRuleSimply(
                                        ruleTitle = article.title.get(langCode),
                                        ruleSummary = combined,
                                        languageCode = langCode
                                    )
                                    aiSummaries[article.id] = summary
                                    aiLoadingMap[article.id] = false
                                }
                            },
                            onQuizPassed = {
                                onAwardQuizPoints(article.id, article.title.en) { awarded ->
                                    if (awarded) {
                                        localCompletedIds = localCompletedIds + article.id
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LinearVsCircularDiagramCard() {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wiki_circular_diagram_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Recycling,
                    contentDescription = null,
                    tint = StreamCompostColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = lStr(R.string.wiki_diagram_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Linear row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StreamHazardColor.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, StreamHazardColor.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = lStr(R.string.wiki_linear_label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = StreamHazardColor
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FlowStepChip(lStr(R.string.wiki_step_take), StreamHazardColor, Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = StreamHazardColor, modifier = Modifier.size(14.dp).padding(horizontal = 2.dp))
                        FlowStepChip(lStr(R.string.wiki_step_make), StreamHazardColor, Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = StreamHazardColor, modifier = Modifier.size(14.dp).padding(horizontal = 2.dp))
                        FlowStepChip(lStr(R.string.wiki_step_dump), StreamHazardColor, Modifier.weight(1f))
                    }
                }
            }

            // Circular row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StreamCompostColor.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, StreamCompostColor.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = lStr(R.string.wiki_circular_label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = StreamCompostColor
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FlowStepChip(lStr(R.string.wiki_step_use), StreamCompostColor, Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = StreamCompostColor, modifier = Modifier.size(14.dp).padding(horizontal = 2.dp))
                        FlowStepChip(lStr(R.string.wiki_step_sort), StreamCompostColor, Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = StreamCompostColor, modifier = Modifier.size(14.dp).padding(horizontal = 2.dp))
                        FlowStepChip(lStr(R.string.wiki_step_reuse), StreamCompostColor, Modifier.weight(1f))
                    }
                    Text(
                        text = lStr(R.string.wiki_circular_loop_caption),
                        style = MaterialTheme.typography.labelSmall,
                        color = StreamCompostColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun FlowStepChip(label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.16f),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.Bold,
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WikiArticleAccordionCard(
    article: WikiArticle,
    langCode: String,
    isExpanded: Boolean,
    isBookmarked: Boolean,
    isQuizCompleted: Boolean,
    aiSummary: String?,
    isAiLoading: Boolean,
    onToggleExpand: () -> Unit,
    onToggleBookmark: () -> Unit,
    onExplainSimplyAi: () -> Unit,
    onQuizPassed: () -> Unit
) {
    val accent = when (article.category) {
        WikiCategory.CIRCULAR_ECONOMY -> StreamCompostColor
        WikiCategory.UN_SDGS -> StreamRecyclingColor
        WikiCategory.GLOBAL_CONVENTIONS -> StreamEwasteColor
        WikiCategory.INDIA_RULES -> StreamHazardColor
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isExpanded) 1.5.dp else 1.dp,
            color = if (isExpanded) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wiki_article_${article.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Accordion Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = article.badge.get(langCode),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (isQuizCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = lStr(R.string.wiki_quiz_done_badge),
                                tint = StreamCompostColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = article.title.get(langCode),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isExpanded) {
                        Text(
                            text = article.summary.get(langCode),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("wiki_bookmark_${article.id}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = lStr(R.string.wiki_bookmark_cd),
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }

            // Expandable Body
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Text(
                        text = article.summary.get(langCode),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // SWM 2026 4-Stream Segregation Highlight Strip
                    if (article.highlightStreams) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StreamMiniPill(lStr(R.string.wiki_stream_wet), StreamCompostColor)
                            StreamMiniPill(lStr(R.string.wiki_stream_dry), StreamRecyclingColor)
                            StreamMiniPill(lStr(R.string.wiki_stream_sanitary), StreamHazardColor)
                            StreamMiniPill(lStr(R.string.wiki_stream_special), StreamEwasteColor)
                        }
                    }

                    // Wikipedia-style body points
                    article.sections.forEach { section ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 7.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Text(
                                text = section.get(langCode),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Explain Simply (AI) button on legal rule cards
                    if (article.isLegalRule) {
                        OutlinedButton(
                            onClick = onExplainSimplyAi,
                            enabled = !isAiLoading,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("wiki_ai_explain_${article.id}")
                        ) {
                            if (isAiLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = lStr(R.string.wiki_explain_simply_ai_btn),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (!aiSummary.isNullOrBlank()) {
                            WikiCalloutBox(
                                icon = Icons.Rounded.AutoAwesome,
                                title = lStr(R.string.wiki_ai_summary_title),
                                body = aiSummary,
                                accent = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // 3 Callout Boxes: Key Takeaway, Citizen Duty, Penalty / Compliance Note
                    WikiCalloutBox(
                        icon = Icons.Rounded.Lightbulb,
                        title = lStr(R.string.wiki_callout_takeaway),
                        body = article.keyTakeaway.get(langCode),
                        accent = StreamCompostColor
                    )
                    WikiCalloutBox(
                        icon = Icons.Rounded.VerifiedUser,
                        title = lStr(R.string.wiki_callout_duty),
                        body = article.citizenDuty.get(langCode),
                        accent = StreamRecyclingColor
                    )
                    WikiCalloutBox(
                        icon = if (article.isLegalRule) Icons.Rounded.Gavel else Icons.Rounded.WarningAmber,
                        title = lStr(R.string.wiki_callout_penalty),
                        body = article.penaltyNote.get(langCode),
                        accent = StreamHazardColor
                    )

                    // Optional Interactive Quick Quiz (+10 Eco-Points)
                    if (article.quiz.isNotEmpty()) {
                        WikiQuickQuizCard(
                            article = article,
                            langCode = langCode,
                            completed = isQuizCompleted,
                            onPassed = onQuizPassed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamMiniPill(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun WikiCalloutBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp).padding(top = 1.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun WikiQuickQuizCard(
    article: WikiArticle,
    langCode: String,
    completed: Boolean,
    onPassed: () -> Unit
) {
    var selectedAnswers by remember(article.id) { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var submitted by remember(article.id) { mutableStateOf(false) }

    val allAnswered = selectedAnswers.size == article.quiz.size
    val correctCount = article.quiz.withIndex().count { (idx, q) -> selectedAnswers[idx] == q.correctIndex }
    val passed = submitted && correctCount == article.quiz.size

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wiki_quiz_card_${article.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = lStr(R.string.wiki_quiz_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (completed) StreamCompostColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (completed) lStr(R.string.wiki_quiz_done_badge) else "+10",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (completed) StreamCompostColor else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            article.quiz.forEachIndexed { qIdx, question ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${qIdx + 1}. ${question.prompt.get(langCode)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    question.options.forEachIndexed { optIdx, option ->
                        val isSelected = selectedAnswers[qIdx] == optIdx
                        val isCorrectOption = optIdx == question.correctIndex
                        val borderColor = when {
                            submitted && isCorrectOption -> StreamCompostColor
                            submitted && isSelected && !isCorrectOption -> StreamHazardColor
                            isSelected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        val bgColor = when {
                            submitted && isCorrectOption -> StreamCompostColor.copy(alpha = 0.12f)
                            submitted && isSelected && !isCorrectOption -> StreamHazardColor.copy(alpha = 0.12f)
                            isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                            else -> MaterialTheme.colorScheme.surface
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bgColor,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !submitted) {
                                    selectedAnswers = selectedAnswers + (qIdx to optIdx)
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = option.get(langCode),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (submitted) {
                Text(
                    text = if (passed) {
                        if (completed) lStr(R.string.wiki_quiz_passed_already)
                        else lStr(R.string.wiki_quiz_passed_awarded)
                    } else {
                        lStr(R.string.wiki_quiz_retry_msg, correctCount, article.quiz.size)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (passed) StreamCompostColor else StreamHazardColor
                )
            }

            if (!submitted) {
                Button(
                    onClick = {
                        submitted = true
                        if (correctCount == article.quiz.size && !completed) {
                            onPassed()
                        }
                    },
                    enabled = allAnswered,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("wiki_quiz_submit_${article.id}")
                ) {
                    Text(lStr(R.string.wiki_quiz_check_btn), fontWeight = FontWeight.Bold)
                }
            } else if (!passed) {
                OutlinedButton(
                    onClick = {
                        selectedAnswers = emptyMap()
                        submitted = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(lStr(R.string.wiki_quiz_try_again_btn), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
