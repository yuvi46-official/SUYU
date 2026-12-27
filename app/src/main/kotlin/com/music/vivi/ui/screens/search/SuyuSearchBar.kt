/**
 * SUYU (C) 2026 Yuvraj Urang
 * Licensed under GPL-3.0
 */

package com.music.vivi.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.music.vivi.R

/** Compact search bar. Opens only on a real tap, never on stray system focus. */
@Composable
fun SuyuSearchBar(
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    active: Boolean,
    onActivate: () -> Unit,
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    onMic: () -> Unit,
    pureBlack: Boolean,
    placeholder: @Composable () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val interaction = remember { MutableInteractionSource() }
    val activate by rememberUpdatedState(onActivate)
    val shape = RoundedCornerShape(12.dp)

    LaunchedEffect(interaction) {
        interaction.interactions.collect { if (it is PressInteraction.Release) activate() }
    }
    LaunchedEffect(active) {
        if (!active) {
            keyboard?.hide()
            focusManager.clearFocus()
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pureBlack) Color.Black else MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(46.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape)
            .border(
                1.dp,
                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else Color.Transparent,
                shape
            )
    ) {
        IconButton(onClick = { if (active) onBack() else activate() }) {
            Icon(
                painter = painterResource(if (active) R.drawable.arrow_back else R.drawable.search),
                contentDescription = stringResource(if (active) R.string.dismiss else R.string.search),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch(query.text) }),
            interactionSource = interaction,
            modifier = Modifier.weight(1f),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.text.isEmpty()) placeholder()
                    field()
                }
            }
        )
        val empty = query.text.isEmpty()
        IconButton(onClick = { if (empty) onMic() else onQueryChange(TextFieldValue("")) }) {
            Icon(
                painter = painterResource(if (empty) R.drawable.mic else R.drawable.close),
                contentDescription = if (empty) stringResource(R.string.voice_search) else null,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
