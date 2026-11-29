package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ProductRatingSummary
import com.example.domain.model.ProductReview
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.GoldTintSurface
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.MutedSand
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RubyError
import com.example.ui.theme.SubtleGoldBorder
import java.util.Locale

@Composable
fun ProductRatingPill(
    summary: ProductRatingSummary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = ObsidianBlack.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = RoyalGold,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = String.format(Locale.US, "%.1f (%d)", summary.averageRating, summary.reviewCount),
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGold,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StarRatingRow(
    rating: Int,
    modifier: Modifier = Modifier,
    starSizeDp: Int = 16
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (star in 1..5) {
            Icon(
                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = null,
                tint = if (star <= rating) RoyalGold else MutedSand.copy(alpha = 0.5f),
                modifier = Modifier.size(starSizeDp.dp)
            )
        }
    }
}

@Composable
fun ProductReviewsSection(
    reviews: List<ProductReview>,
    isLoadingReviews: Boolean,
    reviewsError: String?,
    selectedRating: Int,
    customerNameInput: String,
    commentInput: String,
    isSubmitting: Boolean,
    submitError: String?,
    onSelectRating: (Int) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onCommentChange: (String) -> Unit,
    onSubmitReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val avgRating = if (reviews.isNotEmpty()) reviews.map { it.rating }.average() else 0.0

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(color = SubtleGoldBorder)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.RateReview,
                    contentDescription = null,
                    tint = RoyalGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "تقييمات وآراء الزبائن",
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )
            }
            if (reviews.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = RoyalGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f • (%d)", avgRating, reviews.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Write a new review card
        LuxuryCard(
            containerColor = GoldTintSurface,
            borderColor = RoyalGold.copy(alpha = 0.65f)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "أضف تقييمك للمنتج",
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (star in 1..5) {
                            IconButton(
                                onClick = { onSelectRating(star) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("review_star_$star")
                            ) {
                                Icon(
                                    imageVector = if (star <= selectedRating) {
                                        Icons.Filled.Star
                                    } else {
                                        Icons.Outlined.StarBorder
                                    },
                                    contentDescription = "تقييم $star من 5",
                                    tint = if (star <= selectedRating) RoyalGold else MutedSand,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "$selectedRating / 5",
                        style = MaterialTheme.typography.labelLarge,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = customerNameInput,
                    onValueChange = onCustomerNameChange,
                    label = { Text("الاسم (اختياري)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalGold,
                        unfocusedBorderColor = SubtleGoldBorder,
                        focusedLabelColor = ChampagneGold,
                        unfocusedLabelColor = MutedSand,
                        focusedTextColor = IvoryWhite,
                        unfocusedTextColor = IvoryWhite,
                        focusedContainerColor = DeepCharcoal,
                        unfocusedContainerColor = DeepCharcoal
                    )
                )

                OutlinedTextField(
                    value = commentInput,
                    onValueChange = { if (it.length <= 240) onCommentChange(it) },
                    label = { Text("تعليق قصير حول المنتج") },
                    minLines = 2,
                    maxLines = 3,
                    supportingText = {
                        Text(
                            text = "${commentInput.length}/240",
                            color = MutedSand,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_comment_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalGold,
                        unfocusedBorderColor = SubtleGoldBorder,
                        focusedLabelColor = ChampagneGold,
                        unfocusedLabelColor = MutedSand,
                        focusedTextColor = IvoryWhite,
                        unfocusedTextColor = IvoryWhite,
                        focusedContainerColor = DeepCharcoal,
                        unfocusedContainerColor = DeepCharcoal
                    )
                )

                if (!submitError.isNullOrBlank()) {
                    Text(
                        text = submitError,
                        style = MaterialTheme.typography.bodySmall,
                        color = RubyError
                    )
                }

                GoldButton(
                    text = "نشر التقييم",
                    onClick = onSubmitReview,
                    isLoading = isSubmitting,
                    enabled = !isSubmitting,
                    icon = Icons.Filled.Star,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_review_button")
                )
            }
        }

        if (isLoadingReviews && reviews.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    color = RoyalGold,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp)
                )
            }
        } else if (!reviewsError.isNullOrBlank() && reviews.isEmpty()) {
            Text(
                text = reviewsError,
                style = MaterialTheme.typography.bodySmall,
                color = RubyError
            )
        } else if (reviews.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ElevatedCharcoal,
                border = BorderStroke(1.dp, SubtleGoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "لا توجد تقييمات لهذا المنتج بعد. كن أول من يشارك تجربته!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSand,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reviews.forEach { review ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElevatedCharcoal,
                        border = BorderStroke(1.dp, SubtleGoldBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_item_${review.id}")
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
                                    text = review.customerName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                StarRatingRow(rating = review.rating, starSizeDp = 15)
                            }
                            if (!review.comment.isNullOrBlank()) {
                                Text(
                                    text = review.comment,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryWhite
                                )
                            }
                            if (!review.createdAt.isNullOrBlank()) {
                                Text(
                                    text = review.createdAt.take(10),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSand
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}
