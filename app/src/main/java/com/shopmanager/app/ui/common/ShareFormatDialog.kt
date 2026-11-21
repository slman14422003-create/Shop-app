package com.shopmanager.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp

@Composable
fun ShareFormatDialog(
    onDismiss: () -> Unit,
    onPickImage: () -> Unit,
    onPickText: (() -> Unit)? = null,
    onPickPdf: (() -> Unit)? = null
) {
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("مشاركة") },
        text = { Text("اختر طريقة المشاركة") },
        confirmButton = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(modifier = Modifier.weight(1f), shape = RectangleShape, onClick = {
                    onDismiss()
                    onPickImage()
                }) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.width(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("صورة")
                }
                if (onPickPdf != null) {
                    TextButton(modifier = Modifier.weight(1f), shape = RectangleShape, onClick = {
                        onDismiss()
                        onPickPdf()
                    }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.width(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF")
                    }
                }
                if (onPickText != null) {
                    TextButton(modifier = Modifier.weight(1f), shape = RectangleShape, onClick = {
                        onDismiss()
                        onPickText()
                    }) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.width(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("نص")
                    }
                }
            }
        }
    )
}
