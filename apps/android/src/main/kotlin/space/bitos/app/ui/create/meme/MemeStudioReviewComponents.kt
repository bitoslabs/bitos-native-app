package space.bitos.app.ui.create.meme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.bitos.app.ui.components.BitosPlainTextField
import space.bitos.app.ui.components.BitosTextField
import space.bitos.app.ui.components.PowBadge
import space.bitos.app.ui.components.PowDifficultySelector
import space.bitos.app.ui.designsystem.AppChip
import space.bitos.app.ui.designsystem.AppSwitch
import space.bitos.app.ui.theme.AppIcons
import space.bitos.app.ui.theme.BitOSColors
import space.bitos.app.ui.theme.BitOSSpacing
import space.bitos.core.studio.MemeExportPresets
import space.bitos.core.studio.MemeMode

/** Quick-add creator discovery tags surfaced on the Review & Post screen. */
internal val CreatorQuickTags = listOf("meme", "bitz", "nostr")

/**
 * Sticky top bar for the Meme Studio Review & Post flow with explicit Back
 * affordance (preserves draft caption/tags/options) and hairline divider.
 */
@Composable
internal fun MemeReviewTopBar(
    title: String,
    backEnabled: Boolean,
    backContentDescription: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().background(BitOSColors.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, enabled = backEnabled) {
                Icon(
                    AppIcons.Back,
                    contentDescription = backContentDescription,
                    tint = if (backEnabled) BitOSColors.textPrimary else BitOSColors.textTertiary,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.W700,
                color = BitOSColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = BitOSColors.divider)
    }
}

/**
 * Grouped 16 dp Hero Preview + Caption card combining the dark-framed media
 * thumbnail (with optional "Edit cover" badge and format/duration pill) and
 * the caption input.
 */
@Composable
internal fun MemeReviewHeroCard(
    caption: String,
    onCaptionChange: (String) -> Unit,
    metaLabel: String,
    showEditCover: Boolean,
    onEditCover: () -> Unit,
    thumbnail: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    ReviewGroupCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 92.dp, height = 128.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioCanvasBackdrop)
                    .border(1.dp, BitOSColors.border.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
            ) {
                thumbnail()
                if (showEditCover) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.72f))
                            .clickable(onClickLabel = "Edit cover", onClick = onEditCover)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "Edit cover",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.W700,
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp, start = 4.dp, end = 4.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = metaLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.W600,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 128.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                BitosPlainTextField(
                    value = caption,
                    onValueChange = { onCaptionChange(it.take(300)) },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = BitOSColors.textPrimary),
                    singleLine = false,
                    minLines = 4,
                    maxLines = 5,
                    placeholder = "Write a caption… #tag @mention",
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "${caption.length} / 300",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (caption.length >= 290) BitOSColors.warning else BitOSColors.textTertiary,
                    modifier = Modifier.align(Alignment.End),
                )
            }
        }
    }
}

/**
 * Actionable Preflight Readiness Banner summarizing publish readiness in
 * plain, friendly language with 1-tap fix chips when something blocks publish.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MemePreflightBanner(
    hasMedia: Boolean,
    videoOverLimit: Boolean,
    estimatedSizeLabel: String?,
    coverUploading: Boolean,
    failureMessage: String?,
    readySummary: String,
    onSwitchTo720p: () -> Unit,
    onSwitchToAuto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasBlocker = !hasMedia || videoOverLimit || !failureMessage.isNullOrBlank()
    val isPending = coverUploading && !hasBlocker

    val accent = when {
        hasBlocker -> BitOSColors.error
        isPending -> BitOSColors.warning
        else -> BitOSColors.success
    }
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent.copy(alpha = 0.09f))
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = when {
                    hasBlocker -> AppIcons.ReportSpam
                    isPending -> AppIcons.Schedule
                    else -> AppIcons.CheckCircle
                },
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when {
                        !hasMedia -> "Add media or text first"
                        videoOverLimit -> "File exceeds 64 MB upload limit"
                        !failureMessage.isNullOrBlank() -> "Couldn't publish yet"
                        coverUploading -> "Uploading cover image…"
                        else -> "Ready to publish"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.W700,
                    color = accent,
                )
                Text(
                    text = when {
                        !hasMedia -> "Return to the editor to add a clip, image, or text overlay."
                        videoOverLimit -> "${estimatedSizeLabel ?: "Estimated file"} is over the 64 MB limit. Pick a smaller export preset below."
                        !failureMessage.isNullOrBlank() -> failureMessage
                        coverUploading -> "Finish uploading your custom cover before posting."
                        else -> readySummary
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = BitOSColors.textSecondary,
                )
            }
        }

        if (videoOverLimit) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppChip(
                    text = "Switch to 720p",
                    brand = true,
                    onClick = onSwitchTo720p,
                )
                AppChip(
                    text = "Use Auto",
                    onClick = onSwitchToAuto,
                )
            }
        }
    }
}

/**
 * Export & Quality grouped card with AppChip selectors for Auto / Resolution / Quality
 * and a live estimated MB + green/amber Fits badge.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MemeReviewExportCard(
    preset: MemeExportPresets.Preset,
    manual: Boolean,
    durationMs: Long,
    onAuto: () -> Unit,
    onPick: (MemeExportPresets.Resolution, MemeExportPresets.Quality) -> Unit,
    modifier: Modifier = Modifier,
) {
    val estimatedBytes = MemeExportPresets.estimateBytes(preset, durationMs)
    val sizeLabel = MemeExportPresets.sizeLabel(estimatedBytes)
    val fits = !manual || MemeExportPresets.publishFits(preset, durationMs)

    ReviewGroupCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Export & Quality",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.W700,
                    color = BitOSColors.textPrimary,
                )
                Surface(
                    shape = CircleShape,
                    color = (if (fits) BitOSColors.success else BitOSColors.warning).copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        (if (fits) BitOSColors.success else BitOSColors.warning).copy(alpha = 0.4f),
                    ),
                ) {
                    Text(
                        text = if (fits) "$sizeLabel · Fits" else "$sizeLabel · Over limit",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.W700,
                        color = if (fits) BitOSColors.success else BitOSColors.warning,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppChip(
                    text = "Auto",
                    brand = !manual,
                    onClick = onAuto,
                )
                listOf(
                    MemeExportPresets.Resolution.P1080 to "1080p",
                    MemeExportPresets.Resolution.P720 to "720p",
                    MemeExportPresets.Resolution.P480 to "480p",
                ).forEach { (res, label) ->
                    AppChip(
                        text = label,
                        brand = manual && preset.resolution == res,
                        onClick = { onPick(res, preset.quality) },
                    )
                }
            }

            if (manual) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        MemeExportPresets.Quality.HIGH to "High quality",
                        MemeExportPresets.Quality.MEDIUM to "Balanced",
                        MemeExportPresets.Quality.LOW to "Compact",
                    ).forEach { (q, label) ->
                        AppChip(
                            text = label,
                            active = preset.quality == q,
                            onClick = { onPick(preset.resolution, q) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tags & Discovery grouped card: clean tag input, removable AppChip pills,
 * and quick-add creator tags (#meme, #bitz, #nostr).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MemeReviewTagsCard(
    tags: List<String>,
    tagInput: String,
    onTagInputChange: (String) -> Unit,
    onCommitTag: () -> Unit,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ReviewGroupCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Tags & Discovery",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.W700,
                color = BitOSColors.textPrimary,
            )

            if (tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tags.forEach { tag ->
                        AppChip(
                            text = "#$tag",
                            brand = true,
                            onRemove = { onRemoveTag(tag) },
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BitOSColors.surfaceElevated)
                    .border(1.dp, BitOSColors.border.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 2.dp),
            ) {
                Icon(
                    AppIcons.Hash,
                    contentDescription = null,
                    tint = BitOSColors.textTertiary,
                    modifier = Modifier.size(16.dp),
                )
                BitosPlainTextField(
                    value = tagInput,
                    onValueChange = { raw ->
                        if (raw.endsWith(" ") || raw.endsWith(",")) {
                            onAddTag(raw.dropLast(1))
                            onTagInputChange("")
                        } else {
                            onTagInputChange(raw)
                        }
                    },
                    singleLine = true,
                    placeholder = "Add a tag…",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onCommitTag() }),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp),
                )
            }

            val availableQuickTags = CreatorQuickTags.filter { it !in tags }
            if (availableQuickTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    availableQuickTags.forEach { quick ->
                        AppChip(
                            text = "+ #$quick",
                            onClick = { onAddTag(quick) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Single grouped Publishing Options card with inset 0.5 dp hairline dividers,
 * AppSwitch toggles, license AppChips, PoW selector, and attribution chip.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MemeReviewOptionsCard(
    allowZaps: Boolean,
    onAllowZapsChange: (Boolean) -> Unit,
    cwOn: Boolean,
    onCwChange: (Boolean) -> Unit,
    cwReason: String,
    onCwReasonChange: (String) -> Unit,
    license: String,
    onAllowRemixChange: (Boolean) -> Unit,
    onLicenseChange: (String) -> Unit,
    powBits: Int,
    onPowBitsChange: (Int) -> Unit,
    altText: String,
    onAltTextChange: (String) -> Unit,
    attributionLabel: String?,
    modifier: Modifier = Modifier,
) {
    ReviewGroupCard(modifier = modifier) {
        Column(Modifier.fillMaxWidth()) {
            // Content warning / sensitive toggle
            OptionSwitchRow(
                icon = AppIcons.Lock,
                iconTint = BitOSColors.textSecondary,
                title = "Content warning",
                subtitle = "Blur media behind a tap-to-reveal warning",
                checked = cwOn,
                onCheckedChange = onCwChange,
            )
            if (cwOn) {
                BitosTextField(
                    value = cwReason,
                    onValueChange = { onCwReasonChange(it.take(80)) },
                    placeholder = "Warning reason (e.g. Spoilers, Flashing lights)",
                    singleLine = true,
                    compact = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                )
            }
            OptionDivider()

            // Allow Zaps toggle
            OptionSwitchRow(
                icon = AppIcons.Zap,
                iconTint = BitOSColors.zap,
                title = "Allow Zaps",
                subtitle = "Let viewers send Lightning tips on this post",
                checked = allowZaps,
                onCheckedChange = onAllowZapsChange,
            )
            OptionDivider()

            // Allow Remix toggle + License chips
            OptionSwitchRow(
                icon = AppIcons.Loop,
                iconTint = BitOSColors.primary,
                title = "Allow remix",
                subtitle = "Others can remix with automatic creator credit",
                checked = license != "bitz/all-reserved",
                onCheckedChange = onAllowRemixChange,
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    "CC0-1.0" to "CC0 (Public)",
                    "CC-BY-4.0" to "CC-BY",
                    "bitz/all-reserved" to "Nostr only",
                ).forEach { (code, label) ->
                    AppChip(
                        text = label,
                        brand = license == code,
                        onClick = { onLicenseChange(code) },
                    )
                }
            }
            OptionDivider()

            // Proof of work
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        AppIcons.Sparkles,
                        contentDescription = null,
                        tint = BitOSColors.zap,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Proof of work",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.W600,
                            color = BitOSColors.textPrimary,
                        )
                        Text(
                            "Optional anti-spam stamp added after upload",
                            style = MaterialTheme.typography.labelSmall,
                            color = BitOSColors.textSecondary,
                        )
                    }
                    if (powBits > 0) {
                        PowBadge(difficulty = powBits)
                    }
                }
                PowDifficultySelector(
                    target = powBits,
                    onTargetChange = { onPowBitsChange(it.coerceIn(0, 30)) },
                )
            }

            if (!attributionLabel.isNullOrBlank()) {
                OptionDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppChip(
                        text = attributionLabel,
                        brand = true,
                        leadingIcon = AppIcons.Remix,
                    )
                }
            }

            OptionDivider()
            BitosTextField(
                value = altText,
                onValueChange = onAltTextChange,
                placeholder = "Alt text for accessibility (defaults to caption)",
                singleLine = true,
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            )
        }
    }
}

/**
 * Sticky bottom action bar with `Post to BitOS` primary accent CTA (shows live
 * Exporting → Uploading → Verifying → Publishing progress) and secondary
 * `Save to device` button (works even when signed out).
 */
@Composable
internal fun MemeReviewBottomBar(
    postEnabled: Boolean,
    saveEnabled: Boolean,
    busyStageLabel: String?,
    onPost: () -> Unit,
    onSaveToDevice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(BitOSColors.background)
            .imePadding()
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = BitOSColors.divider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onSaveToDevice,
                enabled = saveEnabled,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BitOSColors.border),
                modifier = Modifier.height(48.dp),
            ) {
                Icon(
                    AppIcons.Download,
                    contentDescription = null,
                    tint = BitOSColors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Save to device",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.W600,
                    color = BitOSColors.textPrimary,
                )
            }

            Button(
                onClick = onPost,
                enabled = postEnabled && busyStageLabel == null,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BitOSColors.primary,
                    contentColor = Color.White,
                    disabledContainerColor = BitOSColors.surfaceElevated,
                    disabledContentColor = BitOSColors.textTertiary,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                if (busyStageLabel != null) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                        color = BitOSColors.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        busyStageLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.W700,
                        maxLines = 1,
                    )
                } else {
                    Text(
                        "Post to BitOS",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.W700,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(BitOSColors.surface.copy(alpha = 0.65f))
            .border(1.dp, BitOSColors.border.copy(alpha = 0.45f), shape),
    ) {
        content()
    }
}

@Composable
private fun OptionSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.W600,
                color = BitOSColors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = BitOSColors.textSecondary,
            )
        }
        AppSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun OptionDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = BitOSColors.divider.copy(alpha = 0.6f),
        modifier = Modifier.padding(start = 42.dp, end = 14.dp),
    )
}
