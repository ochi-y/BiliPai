package com.android.purebilibili.feature.video.ui.section

import com.android.purebilibili.core.ui.components.PageAwareAsyncImage
import com.android.purebilibili.core.ui.AppContentColors

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.android.purebilibili.core.ui.components.appHorizontalScroll as horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import com.android.purebilibili.core.ui.components.appVerticalScroll as verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import com.android.purebilibili.core.ui.AppAlertDialog
import com.android.purebilibili.core.ui.AppSurfaceTokens
import com.android.purebilibili.core.ui.components.AppAssistChip
import com.android.purebilibili.core.ui.components.AppButton
import com.android.purebilibili.core.ui.AdaptiveLoadingIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import com.android.purebilibili.core.ui.components.AppSurface
import com.android.purebilibili.core.ui.components.AppContentCard
import com.android.purebilibili.core.ui.components.AppIcon
import com.android.purebilibili.core.ui.components.AppIconButton
import androidx.compose.material3.MaterialTheme
import com.android.purebilibili.core.ui.AppModalBottomSheet
import com.android.purebilibili.core.ui.components.AppOutlinedTextField
import com.android.purebilibili.core.ui.components.AppText
import com.android.purebilibili.core.ui.components.AppTextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.purebilibili.core.theme.AppUiStyle
import com.android.purebilibili.core.theme.LocalAppUiStyle
import com.android.purebilibili.core.util.LocalWindowSizeClass
import com.android.purebilibili.core.util.WindowWidthSizeClass
import com.android.purebilibili.feature.video.note.VideoNoteBlock
import com.android.purebilibili.feature.video.note.VideoNoteEditorDocument
import com.android.purebilibili.feature.video.note.VideoNoteLoadStatus
import com.android.purebilibili.feature.video.note.VideoNotePublicPreview
import com.android.purebilibili.feature.video.note.VideoNoteUiState
import com.android.purebilibili.feature.video.ui.VideoDetailShapes
import com.android.purebilibili.feature.video.note.hasUnsavedVideoNoteDraft
import com.android.purebilibili.feature.video.note.resolveVideoNotePrimaryActionLabel
import com.android.purebilibili.feature.video.note.resolveVideoNoteEmptyMessage
import com.android.purebilibili.feature.video.note.shouldShowVideoNoteBody
import com.mohamedrejeb.richeditor.model.RichTextState
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.BasicRichText
import com.mohamedrejeb.richeditor.ui.BasicRichTextEditor
import com.mohamedrejeb.richeditor.ui.material3.RichTextEditor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.ui.res.stringResource
import com.android.purebilibili.R
import com.android.purebilibili.core.ui.AppDialogAction

private fun buildVideoNoteDocument(
    title: String,
    richTextState: RichTextState,
    baseDocument: VideoNoteEditorDocument,
    pendingTimestamps: List<VideoNoteBlock.Timestamp>
): VideoNoteEditorDocument {
    val knownTimestamps = (baseDocument.blocks.filterIsInstance<VideoNoteBlock.Timestamp>() + pendingTimestamps)
        .distinctBy { it.label }
    return htmlToDocument(
        title = title,
        html = richTextState.toHtml(),
        timestamps = knownTimestamps
    )
}

@Composable
internal fun VideoNoteEditorField(
    richTextState: RichTextState,
    modifier: Modifier = Modifier
) {
    // richeditor 的编辑器没有内建纵向滚动，长内容依赖外层 scroll 容器。
    Box(
        modifier = modifier
            .verticalScroll(rememberScrollState())
    ) {
        if (LocalAppUiStyle.current == AppUiStyle.MIUIX) {
            // Keep the same rich-text state/history, with Miuix field colors and shape.
            BasicRichTextEditor(
                state = richTextState,
                textStyle = MiuixTheme.textStyles.body1.copy(
                    color = AppSurfaceTokens.onSurface()
                ),
                cursorBrush = SolidColor(AppSurfaceTokens.primary()),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(VideoDetailShapes.field())
                    .background(AppSurfaceTokens.surfaceContainer())
                    .padding(10.dp)
            )
        } else {
            RichTextEditor(
                state = richTextState,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(VideoDetailShapes.field())
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(10.dp)
            )
        }
    }
}
/**
 * 实时预览：BasicRichText 与编辑器共享同一个 RichTextState，
 * 编辑区每次输入预览即时刷新，无需重新解析。
 */
@Composable
internal fun VideoNotePreviewPane(
    richTextState: RichTextState,
    modifier: Modifier = Modifier
) {
    AppSurface(
        modifier = modifier,
        shape = VideoDetailShapes.field(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            AppText(
                text = stringResource(R.string.w10v_live_preview),
                style = MaterialTheme.typography.labelMedium,
                color = AppContentColors.secondaryText(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            BasicRichText(state = richTextState)
        }
    }
}

@Composable
internal fun VideoNotePreviewContent(
    richTextState: RichTextState,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        BasicRichText(state = richTextState)
    }
}

@Composable
internal fun VideoNoteEditorToolbar(
    isBold: Boolean,
    isItalic: Boolean,
    isUnderline: Boolean,
    isStrikethrough: Boolean,
    isHighlighted: Boolean,
    isBulletList: Boolean,
    previewMode: Boolean = false,
    onPreviewToggle: () -> Unit = {},
    onBoldClick: () -> Unit,
    onItalicClick: () -> Unit,
    onUnderlineClick: () -> Unit,
    onStrikethroughClick: () -> Unit,
    onHighlightClick: () -> Unit,
    onBulletClick: () -> Unit,
    onTimestampClick: () -> Unit = {},
    showTimestampButton: Boolean = true,
    onUndoClick: () -> Unit,
    onRedoClick: () -> Unit
) {
    // 横向滚动 + ≥40dp 触控目标：触控笔精确点选与手指操作都稳定。
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        VideoNoteToolbarToggle(
            onClick = onBoldClick,
            active = isBold,
            content = { AppText("B", fontWeight = FontWeight.Bold) }
        )
        VideoNoteToolbarToggle(
            onClick = onItalicClick,
            active = isItalic,
            content = {
                AppText("I", fontStyle = FontStyle.Italic)
            }
        )
        VideoNoteToolbarToggle(
            onClick = onUnderlineClick,
            active = isUnderline,
            content = {
                AppText(
                    "U",
                    textDecoration = TextDecoration.Underline
                )
            }
        )
        VideoNoteToolbarToggle(
            onClick = onStrikethroughClick,
            active = isStrikethrough,
            content = {
                AppText(
                    "S",
                    textDecoration = TextDecoration.LineThrough
                )
            }
        )
        VideoNoteToolbarToggle(
            onClick = onHighlightClick,
            active = isHighlighted,
            content = {
                AppIcon(
                    Icons.Outlined.FormatColorFill,
                    contentDescription = stringResource(R.string.w10v_highlight),
                    tint = if (isHighlighted) AppContentColors.onAccent()
                    else AppContentColors.secondaryText(),
                )
            }
        )
        VideoNoteToolbarToggle(
            onClick = onBulletClick,
            active = isBulletList,
            content = {
                AppIcon(
                    Icons.Outlined.FormatListBulleted,
                    contentDescription = stringResource(R.string.w10v_bullet_list),
                    tint = if (isBulletList) AppContentColors.onAccent()
                    else AppContentColors.secondaryText(),
                )
            }
        )
        if (showTimestampButton) {
            VideoNoteToolbarToggle(
                onClick = onTimestampClick,
                active = false,
                content = {
                    AppIcon(Icons.Outlined.AccessTime, contentDescription = stringResource(R.string.w10v_insert_timestamp_short))
                }
            )
        }
        VideoNoteToolbarToggle(
            onClick = onPreviewToggle,
            active = previewMode,
            content = {
                AppIcon(
                    if (previewMode) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = stringResource(if (previewMode) R.string.w10v_back_to_edit else R.string.w10v_live_preview)
                )
            }
        )
        VideoNoteToolbarToggle(
            onClick = onUndoClick,
            active = false,
            content = {
                AppIcon(Icons.AutoMirrored.Outlined.Undo, contentDescription = stringResource(R.string.w10v_undo))
            }
        )
        VideoNoteToolbarToggle(
            onClick = onRedoClick,
            active = false,
            content = {
                AppIcon(Icons.AutoMirrored.Outlined.Redo, contentDescription = stringResource(R.string.w10v_redo))
            }
        )
    }
}

/** 工具栏开关按钮：激活态用主色底标示当前光标处样式（对齐常见移动端编辑器）。 */
@Composable
internal fun VideoNoteToolbarToggle(
    onClick: () -> Unit,
    active: Boolean,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(VideoDetailShapes.field())
            .background(
                if (active) AppContentColors.accent()
                else Color.Transparent
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

internal val VideoNoteHighlightColor = Color(0xFFFFF359)

private const val NOTE_HTML_STYLE = "background-color:#FFF359"

/**
 * 文档 → 编辑器 HTML。走 richeditor 的 HTML 通道而不是 Markdown：
 * Markdown 解析器不支持高亮（`==` 会按字面显示），HTML 通道可完整往返
 * 粗体/斜体/下划线/删除线/高亮/列表。
 */
internal fun documentToHtml(document: VideoNoteEditorDocument): String {
    val builder = StringBuilder()
    document.blocks.forEach { block ->
        when (block) {
            is VideoNoteBlock.Text -> {
                val content = block.text.removeSuffix("\n")
                if (content.isBlank()) return@forEach
                if (block.unorderedList) {
                    builder.append("<ul>")
                    content.split('\n').filter { it.isNotBlank() }.forEach { line ->
                        builder.append("<li>")
                        builder.append(
                            wrapNoteHtmlStyle(
                                text = escapeNoteHtmlText(line),
                                bold = block.bold,
                                italic = block.italic,
                                underline = block.underline,
                                strikethrough = block.strikethrough,
                                highlight = block.highlight,
                            )
                        )
                        builder.append("</li>")
                    }
                    builder.append("</ul>")
                } else {
                    builder.append("<p>")
                    builder.append(
                        wrapNoteHtmlStyle(
                            text = escapeNoteHtmlText(content).replace("\n", "<br>"),
                            bold = block.bold,
                            italic = block.italic,
                            underline = block.underline,
                            strikethrough = block.strikethrough,
                            highlight = block.highlight,
                        )
                    )
                    builder.append("</p>")
                }
            }
            is VideoNoteBlock.Quote -> {
                val content = block.text.removeSuffix("\n")
                if (content.isBlank()) return@forEach
                builder.append("<blockquote>")
                builder.append(escapeNoteHtmlText(content).replace("\n", "<br>"))
                builder.append("</blockquote>")
            }
            is VideoNoteBlock.Timestamp -> builder.append("<p>[${block.label}]</p>")
        }
    }
    return builder.toString().ifEmpty { "<p></p>" }
}

private fun escapeNoteHtmlText(text: String): String {
    return text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}

private fun wrapNoteHtmlStyle(
    text: String,
    bold: Boolean,
    italic: Boolean,
    underline: Boolean,
    strikethrough: Boolean,
    highlight: Boolean,
): String {
    var result = text
    if (bold) result = "<b>$result</b>"
    if (italic) result = "<i>$result</i>"
    if (underline) result = "<u>$result</u>"
    if (strikethrough) result = "<s>$result</s>"
    if (highlight) result = "<span style=\"$NOTE_HTML_STYLE\">$result</span>"
    return result
}

/** 编辑器产出的机器 HTML 的一次解析结果（段落级别，粗粒度样式与文档模型对齐）。 */
private data class NoteHtmlParagraph(
    val html: String,
    val unorderedList: Boolean,
    val quote: Boolean = false
)

/**
 * 编辑器 HTML → 文档。toHtml() 的输出是机器生成的扁平结构（p/li/b/i/u/s + background span），
 * 这里按段落提取文本与整段样式；时间戳以 `[label]` 文本标记保留，由 timestamps 按序回填。
 */
internal fun htmlToDocument(
    title: String,
    html: String,
    timestamps: List<VideoNoteBlock.Timestamp>
): VideoNoteEditorDocument {
    val paragraphs = parseNoteHtmlParagraphs(html)
    val runs = paragraphs.mapNotNull { paragraph ->
        val plain = decodeNoteHtmlText(paragraph.html)
        if (plain.isBlank()) return@mapNotNull null
        NoteStyleRun(
            text = plain,
            bold = paragraph.html.contains("<b>") || paragraph.html.contains("<strong>"),
            italic = paragraph.html.contains("<i>") || paragraph.html.contains("<em>"),
            underline = paragraph.html.contains("<u>"),
            strikethrough = paragraph.html.contains("<s>") ||
                paragraph.html.contains("<strike>") ||
                paragraph.html.contains("<del>"),
            highlight = paragraph.html.contains("background", ignoreCase = true),
            unorderedList = paragraph.unorderedList,
            quote = paragraph.quote
        )
    }
    val blocks = mutableListOf<VideoNoteBlock>()
    val remainingRuns = mergeConsecutiveNoteRuns(runs)
    val timestampQueue = ArrayDeque(timestamps.distinctBy { it.label })
    remainingRuns.forEach { run ->
        var segment = run.text
        // 时间戳标记按出现顺序回填为时间戳块。
        while (true) {
            val next = timestampQueue.firstOrNull() ?: break
            val marker = "[${next.label}]"
            val index = segment.indexOf(marker)
            if (index < 0) {
                timestampQueue.removeFirst()
                continue
            }
            segment.take(index).takeIf { it.isNotEmpty() }?.let {
                blocks += run.toTextBlock(it)
            }
            blocks += next
            timestampQueue.removeFirst()
            segment = segment.drop(index + marker.length)
        }
        if (segment.isNotBlank() || blocks.isEmpty()) {
            blocks += run.toTextBlock(segment)
        }
    }
    timestampQueue.forEach { blocks += it }
    return VideoNoteEditorDocument(
        title = title,
        blocks = blocks.ifEmpty { listOf(VideoNoteBlock.Text("")) }
    )
}

private data class NoteStyleRun(
    val text: String,
    val bold: Boolean,
    val italic: Boolean,
    val underline: Boolean,
    val strikethrough: Boolean,
    val highlight: Boolean,
    val unorderedList: Boolean,
    val quote: Boolean = false
) {
    fun toTextBlock(text: String): VideoNoteBlock =
        if (quote) {
            VideoNoteBlock.Quote(text = text)
        } else {
            VideoNoteBlock.Text(
                text = text,
                bold = bold,
                italic = italic,
                underline = underline,
                strikethrough = strikethrough,
                highlight = highlight,
                unorderedList = unorderedList
            )
        }
}

private fun mergeConsecutiveNoteRuns(runs: List<NoteStyleRun>): List<NoteStyleRun> {
    if (runs.isEmpty()) return runs
    val merged = mutableListOf<NoteStyleRun>()
    runs.forEach { run ->
        val last = merged.lastOrNull()
        if (last != null && last.bold == run.bold && last.italic == run.italic &&
            last.underline == run.underline && last.strikethrough == run.strikethrough &&
            last.highlight == run.highlight && last.unorderedList == run.unorderedList &&
            last.quote == run.quote
        ) {
            merged[merged.lastIndex] = last.copy(
                text = last.text + "\n" + run.text
            )
        } else {
            merged += run
        }
    }
    return merged
}

/** 解析 toHtml() 输出为有序段落（p/li），兼容 ul/ol 与 h1-h6 块。 */
private fun parseNoteHtmlParagraphs(html: String): List<NoteHtmlParagraph> {
    val paragraphs = mutableListOf<NoteHtmlParagraph>()
    val blockRegex = Regex(
        pattern = "<(p|li|h[1-6]|blockquote)[^>]*>(.*?)</\\1>",
        options = setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )
    blockRegex.findAll(html).forEach { match ->
        val tagName = match.groupValues[1].lowercase()
        paragraphs += NoteHtmlParagraph(
            html = match.groupValues[2],
            unorderedList = tagName == "li",
            quote = tagName == "blockquote"
        )
    }
    if (paragraphs.isEmpty() && html.isNotBlank()) {
        // 兜底：没有块级标签时把整体当纯文本。
        paragraphs += NoteHtmlParagraph(html = html, unorderedList = false)
    }
    return paragraphs
}

private fun decodeNoteHtmlText(html: String): String {
    return html
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .trim('\n', ' ')
}
