package com.example.ui

import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdConfig
import com.example.data.NoticeConfig
import com.example.data.UiState
import com.example.data.UpdateConfig
import com.example.data.formatTimestamp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoticeAndAdsTab(
    noticeConfigState: UiState<NoticeConfig>,
    adConfigState: UiState<AdConfig>,
    updateConfigState: UiState<UpdateConfig>,
    isMutating: Boolean,
    onSaveAd: (
        enabled: Boolean,
        durationSeconds: Long,
        title: String,
        message: String,
        imageUrl: String,
        targetUrl: String,
        buttonText: String
    ) -> Unit,
    onSaveNotice: (enabled: Boolean, title: String, message: String, type: String) -> Unit,
    onSaveUpdate: (
        enabled: Boolean,
        forceUpdate: Boolean,
        latestVersion: String,
        message: String,
        downloadUrl: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val liveAd = (adConfigState as? UiState.Success)?.data ?: AdConfig()
    val liveNotice = (noticeConfigState as? UiState.Success)?.data ?: NoticeConfig()
    val liveUpdate = (updateConfigState as? UiState.Success)?.data ?: UpdateConfig()

    // 5-Second Ad form state
    var adEnabled by remember { mutableStateOf(liveAd.enabled) }
    var adDuration by remember { mutableLongStateOf(liveAd.durationSeconds) }
    var adTitle by remember { mutableStateOf(liveAd.title) }
    var adMessage by remember { mutableStateOf(liveAd.message) }
    var adImageUrl by remember { mutableStateOf(liveAd.imageUrl) }
    var adTargetUrl by remember { mutableStateOf(liveAd.targetUrl) }
    var adButtonText by remember { mutableStateOf(liveAd.buttonText) }

    LaunchedEffect(liveAd) {
        adEnabled = liveAd.enabled
        adDuration = liveAd.durationSeconds
        adTitle = liveAd.title
        adMessage = liveAd.message
        adImageUrl = liveAd.imageUrl
        adTargetUrl = liveAd.targetUrl
        adButtonText = liveAd.buttonText
    }

    // Notice form state
    var noticeEnabled by remember { mutableStateOf(liveNotice.enabled) }
    var noticeType by remember { mutableStateOf(liveNotice.type) }
    var noticeTitle by remember { mutableStateOf(liveNotice.title) }
    var noticeMessage by remember { mutableStateOf(liveNotice.message) }

    LaunchedEffect(liveNotice) {
        noticeEnabled = liveNotice.enabled
        noticeType = liveNotice.type
        noticeTitle = liveNotice.title
        noticeMessage = liveNotice.message
    }

    // Update form state
    var updateEnabled by remember { mutableStateOf(liveUpdate.enabled) }
    var forceUpdate by remember { mutableStateOf(liveUpdate.forceUpdate) }
    var latestVersion by remember { mutableStateOf(liveUpdate.latestVersion) }
    var updateMessage by remember { mutableStateOf(liveUpdate.message) }
    var downloadUrl by remember { mutableStateOf(liveUpdate.downloadUrl) }

    LaunchedEffect(liveUpdate) {
        updateEnabled = liveUpdate.enabled
        forceUpdate = liveUpdate.forceUpdate
        latestVersion = liveUpdate.latestVersion
        updateMessage = liveUpdate.message
        downloadUrl = liveUpdate.downloadUrl
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. 5-Second Ad Control Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (adEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant,
                        MaterialTheme.shapes.large
                    )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Campaign,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Column {
                                Text(
                                    text = "৫ সেকেন্ডের অ্যাড কন্ট্রোল",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "অ্যাপ খুললে ইউজাররা নির্ধারিত সময় অ্যাড দেখবে",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = adEnabled,
                            onCheckedChange = { adEnabled = it },
                            modifier = Modifier.testTag("ad_enabled_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "অ্যাডের সময় (সেকেন্ড):",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(3L, 5L, 10L, 15L).forEach { sec ->
                            FilterChip(
                                selected = adDuration == sec,
                                onClick = { adDuration = sec },
                                label = { Text("${sec} সেকেন্ড") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = adTitle,
                        onValueChange = { adTitle = it },
                        label = { Text("অ্যাডের শিরোনাম") },
                        placeholder = { Text("যেমন: নতুন ইসলামিক বই ও আপডেট!") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = adMessage,
                        onValueChange = { adMessage = it },
                        label = { Text("অ্যাডের বিস্তারিত লেখা") },
                        placeholder = { Text("অ্যাডে কী লেখা দেখাবে লিখুন...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = adImageUrl,
                        onValueChange = { adImageUrl = it },
                        label = { Text("ছবির লিংক (ঐচ্ছিক)") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = adTargetUrl,
                        onValueChange = { adTargetUrl = it },
                        label = { Text("ক্লিক করলে যে লিংকে যাবে (ঐচ্ছিক)") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = adButtonText,
                        onValueChange = { adButtonText = it },
                        label = { Text("বাটনের লেখা") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Simple Live Preview of 5s Ad
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "অ্যাড প্রিভিউ",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "${adDuration} সেকেন্ড পর স্কিপ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = adTitle.ifBlank { "অ্যাডের শিরোনাম এখানে দেখাবে" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = adMessage.ifBlank { "অ্যাডের মেসেজ এখানে দেখাবে..." },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (liveAd.updatedAt != null) {
                        Text(
                            text = "সর্বশেষ সেভ: ${formatTimestamp(liveAd.updatedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = {
                            onSaveAd(adEnabled, adDuration, adTitle, adMessage, adImageUrl, adTargetUrl, adButtonText)
                        },
                        enabled = !isMutating,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_ad_button")
                    ) {
                        Icon(imageVector = Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (adEnabled) "অ্যাড সেভ ও চালু করুন" else "অ্যাড সেটিংস সেভ করুন")
                    }
                }
            }
        }

        // 2. Notice Sender Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (noticeEnabled) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant,
                        MaterialTheme.shapes.large
                    )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                            Column {
                                Text(
                                    text = "নোটিশ পাঠান",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "সব ইউজারের অ্যাপের স্ক্রিনে নোটিশ দেখাবে",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = noticeEnabled,
                            onCheckedChange = { noticeEnabled = it },
                            modifier = Modifier.testTag("notice_enabled_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("INFO" to "সাধারণ তথ্য", "URGENT" to "জরুরি", "EVENT" to "নতুন বার্তা").forEach { (code, label) ->
                            FilterChip(
                                selected = noticeType == code,
                                onClick = { noticeType = code },
                                label = { Text(label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = noticeTitle,
                        onValueChange = { noticeTitle = it },
                        label = { Text("নোটিশের শিরোনাম") },
                        placeholder = { Text("যেমন: জরুরি ঘোষণা") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = noticeMessage,
                        onValueChange = { noticeMessage = it },
                        label = { Text("নোটিশের বিস্তারিত বার্তা") },
                        placeholder = { Text("ইউজারের জন্য বার্তা লিখুন...") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (liveNotice.updatedAt != null) {
                        Text(
                            text = "সর্বশেষ আপডেট: ${formatTimestamp(liveNotice.updatedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = { onSaveNotice(noticeEnabled, noticeTitle, noticeMessage, noticeType) },
                        enabled = !isMutating,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_notice_button")
                    ) {
                        Icon(imageVector = Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (noticeEnabled) "নোটিশ সেভ ও পাঠান" else "নোটিশ সেভ করুন")
                    }
                }
            }
        }

        // 3. App Update Control Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(26.dp)
                            )
                            Column {
                                Text(
                                    text = "অ্যাপ আপডেট নিয়ন্ত্রণ",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "নতুন ভার্সন এলে ইউজারকে আপডেট মেসেজ দেখান",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = updateEnabled,
                            onCheckedChange = { updateEnabled = it }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("বাধ্যতামূলক আপডেট (Force Update)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = forceUpdate, onCheckedChange = { forceUpdate = it })
                    }

                    OutlinedTextField(
                        value = latestVersion,
                        onValueChange = { latestVersion = it },
                        label = { Text("নতুন ভার্সন (যেমন: 1.0.1)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = updateMessage,
                        onValueChange = { updateMessage = it },
                        label = { Text("আপডেটের বার্তা") },
                        placeholder = { Text("নতুন ফিচার পেতে অ্যাপ আপডেট করুন") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = downloadUrl,
                        onValueChange = { downloadUrl = it },
                        label = { Text("ডাউনলোড / Play Store লিংক") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSaveUpdate(updateEnabled, forceUpdate, latestVersion, updateMessage, downloadUrl)
                        },
                        enabled = !isMutating,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_update_button")
                    ) {
                        Icon(imageVector = Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("আপডেট সেটিংস সেভ করুন")
                    }
                }
            }
        }
    }
}
