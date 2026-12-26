package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ART_CATEGORIES
import com.example.data.model.ArtistProfile
import com.example.data.util.CommissionCalculator
import com.example.ui.components.CommissionBreakdownCard
import com.example.ui.components.GoldOutlineButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.IntegrationNoticeBanner
import com.example.ui.components.LuxuryCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.ObsidianBlack

@Composable
fun CommissionRequestScreen(
    artists: List<ArtistProfile>,
    preselectedArtistId: String?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmit: (
        artistId: String,
        artistName: String,
        category: String,
        style: String,
        size: String,
        requirements: String,
        budgetInr: Long,
        expectedDate: String,
        revisionPolicy: String,
        referenceUrls: List<String>
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedArtistId by remember(artists, preselectedArtistId) {
        mutableStateOf(preselectedArtistId ?: artists.firstOrNull()?.userId ?: "")
    }
    var category by remember { mutableStateOf("Realistic Portrait") }
    var style by remember { mutableStateOf("Graphite Hyperrealism") }
    var size by remember { mutableStateOf("12 x 16 in (A3)") }
    var requirements by remember { mutableStateOf("") }
    var budgetText by remember { mutableStateOf("3500") }
    var expectedDate by remember { mutableStateOf("Within 14 days") }
    var revisionPolicy by remember { mutableStateOf("Up to 2 minor revisions before final protective packaging.") }
    var referenceUrlInput by remember { mutableStateOf("") }
    var pickedPhotoCount by remember { mutableStateOf(0) }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris: List<Uri> ->
        pickedPhotoCount = uris.size
    }

    val selectedArtist = artists.firstOrNull { it.userId == selectedArtistId }
    val budgetInr = budgetText.toLongOrNull() ?: 0L
    val breakdown = remember(budgetInr) { CommissionCalculator.calculate(budgetInr, 0L) }
    val sizeOptions = listOf("8 x 12 in (A4)", "12 x 16 in (A3)", "18 x 24 in", "24 x 36 in", "Custom Size")

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("commission_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
                }
                Text("Request Custom Art", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            }
        }

        if (artists.isEmpty()) {
            item {
                IntegrationNoticeBanner(
                    title = "No Artists Available Yet",
                    body = "Once an artist registers a studio profile in ArtConnect, you can select them here to submit a custom commission."
                )
            }
        } else {
            item {
                Text("Select Artist", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(artists, key = { it.userId }) { artist ->
                        FilterChip(
                            selected = selectedArtistId == artist.userId,
                            onClick = { selectedArtistId = artist.userId },
                            label = { Text(artist.studioName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LuxuryGold,
                                selectedLabelColor = ObsidianBlack
                            )
                        )
                    }
                }
            }
        }

        item {
            Text("Category", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ART_CATEGORIES) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LuxuryGold,
                            selectedLabelColor = ObsidianBlack
                        )
                    )
                }
            }
        }

        item {
            Text("Artwork Size", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sizeOptions) { s ->
                    FilterChip(
                        selected = size == s,
                        onClick = { size = s },
                        label = { Text(s) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LuxuryGold,
                            selectedLabelColor = ObsidianBlack
                        )
                    )
                }
            }
        }

        item {
            LuxuryCard {
                OutlinedTextField(
                    value = style,
                    onValueChange = { style = it },
                    label = { Text("Art Style / Medium Preference") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = requirements,
                    onValueChange = { requirements = it },
                    label = { Text("Detailed Requirements*") },
                    placeholder = { Text("Subjects, background tone, framing preference, occasion...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("commission_requirements_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Budget (₹)*") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = expectedDate,
                        onValueChange = { expectedDate = it },
                        label = { Text("Expected Delivery") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = revisionPolicy,
                    onValueChange = { revisionPolicy = it },
                    label = { Text("Revision Policy") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reference Photos", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                    GoldOutlineButton(
                        text = if (pickedPhotoCount > 0) "$pickedPhotoCount Photo(s) Selected" else "Select Reference Photos",
                        icon = Icons.Outlined.AddPhotoAlternate,
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pick_reference_photos"
                    )
                    Text(
                        "Firebase Storage upload requires manual Firebase Console setup. You may also paste HTTPS image links below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = referenceUrlInput,
                        onValueChange = { referenceUrlInput = it },
                        label = { Text("Reference HTTPS URL (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (budgetInr >= 100L) {
            item {
                CommissionBreakdownCard(breakdown = breakdown)
            }
        }

        item {
            GoldPrimaryButton(
                text = if (isBusy) "Submitting..." else "Submit Commission Request",
                icon = Icons.Outlined.Brush,
                enabled = !isBusy && selectedArtist != null && requirements.trim().length >= 5 && budgetInr >= 100L,
                onClick = {
                    val artist = selectedArtist ?: return@GoldPrimaryButton
                    val refs = if (referenceUrlInput.startsWith("https://")) listOf(referenceUrlInput.trim()) else emptyList()
                    onSubmit(
                        artist.userId,
                        artist.studioName,
                        category,
                        style,
                        size,
                        requirements,
                        budgetInr,
                        expectedDate,
                        revisionPolicy,
                        refs
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "submit_commission_button"
            )
        }
    }
}
