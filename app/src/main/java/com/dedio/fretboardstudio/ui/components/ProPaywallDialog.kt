package com.dedio.fretboardstudio.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dedio.fretboardstudio.billing.ProProductInfo
import com.dedio.fretboardstudio.billing.ProStatus
import com.dedio.fretboardstudio.model.UiLanguage
import com.dedio.fretboardstudio.model.UiStrings

/** One dialog reused by every blocked entry point. No invented price, no urgency tricks. */
@Composable
fun ProPaywallDialog(
    language: UiLanguage,
    status: ProStatus,
    productInfo: ProProductInfo,
    onBuy: () -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = UiStrings(language)
    LaunchedEffect(status.access) {
        if (status.isPro) onDismiss()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.proSection,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(strings.proBenefits, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = if (productInfo.canPurchase) {
                        "${strings.proBuy}: ${productInfo.formattedPrice}"
                    } else {
                        strings.proPriceUnavailable
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = strings.proOneTime,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (status.isPending) {
                    Text(
                        text = strings.proPending,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.tertiary,
                        fontSize = 13.sp,
                    )
                }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onRestore) { Text(strings.proRestore) }
                TextButton(onClick = onDismiss) { Text(strings.close) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onBuy,
                enabled = productInfo.canPurchase && !status.isPending && !status.isPro,
            ) {
                Text(
                    if (productInfo.canPurchase) {
                        "${strings.proBuy} · ${productInfo.formattedPrice}"
                    } else {
                        strings.proBuy
                    }
                )
            }
        },
    )
}
