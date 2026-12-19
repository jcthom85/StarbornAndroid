package com.example.starborn.feature.exploration.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.starborn.data.local.Theme
import com.example.starborn.domain.model.ShopAction
import com.example.starborn.feature.exploration.presentation.RoomObjectOffer
import com.example.starborn.feature.exploration.viewmodel.NarrationPrompt
import com.example.starborn.ui.components.StarbornDialogActionRow
import com.example.starborn.ui.components.StarbornDialogTone
import com.example.starborn.ui.components.maestroTag
import com.example.starborn.ui.theme.themeColor

/** Activity choice using the same frame as room inspections; body taps never execute it. */
@Composable
fun RoomObjectOfferDialog(
    offer: RoomObjectOffer,
    theme: Theme?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val isShop = offer.action is ShopAction
    val tone = if (isShop) StarbornDialogTone.GOLD
        else StarbornDialogTone.SKY.withRoomAccent(themeColor(theme?.accent, Color.Unspecified))
    val badgeLabel = if (isShop) "Merchant" else "Interact"
    val cleanTitle = offer.title.replace(Regex("^\\[\\s*[^\\]]*Shop\\s*\\]\\s*"), "").trim()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        NarrationCard(
            prompt = NarrationPrompt(offer.detail, tapToDismiss = false),
            theme = theme,
            onDismiss = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 440.dp),
            title = cleanTitle,
            badgeLabel = badgeLabel,
            tone = tone,
            actions = {
                StarbornDialogActionRow(
                    primaryLabel = offer.confirmLabel,
                    onPrimary = onConfirm,
                    tone = tone,
                    primaryModifier = Modifier.maestroTag("room-offer-confirm"),
                    dismissLabel = "Back",
                    onDismiss = onDismiss
                )
            }
        )
    }
}
