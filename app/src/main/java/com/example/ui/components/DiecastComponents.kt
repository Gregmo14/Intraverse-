package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CarDisposition
import com.example.data.model.CurrencyFormatter
import com.example.data.model.HotWheelsCar
import com.example.data.model.PackagingType
import com.example.data.model.SellingStrategy
import com.example.data.model.SeriesLine
import com.example.data.model.ValueSource
import com.example.ui.theme.ChromeBorder
import com.example.ui.theme.DisplaySurface
import com.example.ui.theme.GunmetalCard
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MintEmeraldSoft
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PremiumViolet
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.SecondaryInk
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SpectraBlue
import com.example.ui.theme.SpectraBlueSoft
import com.example.ui.theme.SpectraGold
import com.example.ui.theme.SpectraGoldSoft
import com.example.ui.theme.TrackOrange
import com.example.ui.theme.TrackOrangeSoft
import com.example.ui.theme.TradeTeal

fun seriesLineColor(line: SeriesLine): Color = when (line) {
    SeriesLine.SUPER_TREASURE_HUNT -> SpectraGold
    SeriesLine.TREASURE_HUNT -> TradeTeal
    SeriesLine.RLC -> SignalCoral
    SeriesLine.PREMIUM -> PremiumViolet
    SeriesLine.VINTAGE_REDLINE -> TrackOrange
    SeriesLine.SILVER_SERIES -> SpectraBlue
    SeriesLine.MAINLINE -> SecondaryInk
}

@Composable
fun PillBadge(
    text: String,
    accent: Color,
    background: Color = accent.copy(alpha = 0.14f),
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            maxLines = 1,
        )
    }
}

@Composable
fun ValueSourceBadge(valueSource: ValueSource) {
    val (color, bg) = when (valueSource) {
        ValueSource.VERIFIED_COMP -> MintEmerald to MintEmeraldSoft
        ValueSource.MANUAL -> SpectraBlue to SpectraBlueSoft
        ValueSource.ESTIMATED -> SpectraGold to SpectraGoldSoft
    }
    PillBadge(text = valueSource.shortBadge, accent = color, background = bg)
}

@Composable
fun StrategyBadge(strategy: SellingStrategy) {
    val color = when (strategy) {
        SellingStrategy.INDIVIDUAL_LISTING -> TrackOrange
        SellingStrategy.BULK_LOT -> SpectraBlue
        SellingStrategy.HOLD_KEEP -> SecondaryInk
    }
    PillBadge(text = strategy.shortTag, accent = color)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CarInventoryCard(
    car: HotWheelsCar,
    onClick: () -> Unit,
    onIncrementQty: () -> Unit,
    onDecrementQty: () -> Unit,
    onVerifyBaseClick: (() -> Unit)? = null,
) {
    val line = car.seriesLineEnum
    val accent = seriesLineColor(line)
    val packaging = car.packagingTypeEnum
    val disposition = car.dispositionEnum

    Surface(
        color = GunmetalCard,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ChromeBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("car_card_${car.id}"),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Rarity stripe
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(132.dp)
                    .background(accent),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = car.castingName,
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = listOfNotNull(
                            car.make?.takeIf { it.isNotBlank() },
                            car.series?.takeIf { it.isNotBlank() },
                            car.releaseYear?.toString(),
                            car.color?.takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = CurrencyFormatter.formatCents(car.totalValueCents),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (car.valueSourceEnum == ValueSource.VERIFIED_COMP) MintEmerald else SpectraGold,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (car.quantity > 1L) {
                                Text(
                                    text = "${CurrencyFormatter.formatCents(car.unitValueCents)} ea",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedInk,
                                )
                            }
                            ValueSourceBadge(car.valueSourceEnum)
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PillBadge(text = line.shortTag, accent = accent)
                    PillBadge(
                        text = if (packaging == PackagingType.CARDED) "CARDED" else "LOOSE",
                        accent = if (packaging == PackagingType.CARDED) SpectraGold else SpectraBlue,
                    )
                    if (car.quantity > 1L) {
                        PillBadge(text = "DUP ×${car.quantity}", accent = SpectraBlue, background = SpectraBlueSoft)
                    }
                    if (disposition != CarDisposition.UNSORTED) {
                        StrategyBadge(car.sellingStrategyEnum)
                    } else {
                        PillBadge(text = "UNSORTED", accent = TrackOrange, background = TrackOrangeSoft)
                    }
                    if (car.baseVerified) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MintEmeraldSoft)
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(11.dp))
                            Text(
                                text = car.baseCode?.takeIf { it.isNotBlank() } ?: "BASE OK",
                                style = MaterialTheme.typography.labelSmall,
                                color = MintEmerald,
                            )
                        }
                    }
                    car.binName?.takeIf { it.isNotBlank() }?.let { bin ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(DisplaySurface)
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = SecondaryInk, modifier = Modifier.size(11.dp))
                            Text(text = bin, style = MaterialTheme.typography.labelSmall, color = SecondaryInk, maxLines = 1)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Quick +/- count stepper with 48dp touch targets
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(DisplaySurface)
                            .border(1.dp, ChromeBorder, RoundedCornerShape(10.dp)),
                    ) {
                        IconButton(
                            onClick = onDecrementQty,
                            enabled = car.quantity > 1L,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("decrement_qty_${car.id}"),
                        ) {
                            Icon(
                                Icons.Rounded.Remove,
                                contentDescription = "Decrease quantity",
                                tint = if (car.quantity > 1L) PrimaryInk else MutedInk,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = "×${car.quantity}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryInk,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        IconButton(
                            onClick = onIncrementQty,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("increment_qty_${car.id}"),
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Increase quantity",
                                tint = TrackOrange,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    if ((car.needsVerification && !car.baseVerified) && onVerifyBaseClick != null) {
                        TextButton(
                            onClick = onVerifyBaseClick,
                            modifier = Modifier.testTag("verify_base_${car.id}"),
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = TrackOrange, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Verify Baseplate", color = TrackOrange, style = MaterialTheme.typography.labelMedium)
                        }
                    } else if (car.rareFindWorthResearch) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SpectraGold, modifier = Modifier.size(14.dp))
                            Text("Rare / Research", style = MaterialTheme.typography.labelSmall, color = SpectraGold)
                        }
                    }
                }
            }
        }
    }
}
