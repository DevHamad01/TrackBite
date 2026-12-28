package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardBorder
import com.example.ui.theme.TextPrimary

/** Read-only field that opens a picker. A text field swallows taps itself, so an overlay takes them. */
@Composable
fun PickerField(
    value: String,
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    iconTint: Color = TextPrimary,
    showBorder: Boolean = true,
    textStyle: TextStyle = LocalTextStyle.current
) {
    val border = if (showBorder) CardBorder else Color.Transparent
    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            textStyle = textStyle,
            label = label?.let { { Text(it, fontSize = 12.sp) } },
            trailingIcon = { Icon(imageVector = icon, contentDescription = null, tint = iconTint) },
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = border, unfocusedBorderColor = border),
            modifier = Modifier.fillMaxWidth()
        )
        Box(modifier = Modifier.matchParentSize().clickable(onClickLabel = description, onClick = onClick))
    }
}
