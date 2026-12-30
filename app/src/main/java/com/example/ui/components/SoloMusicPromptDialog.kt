package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.SoloActivityEntity
import com.example.data.decodeMusicTracks
import com.example.ui.theme.VelonTokens

@Composable
fun SoloMusicPromptDialog(
    solo: SoloActivityEntity,
    loopPlaylist: Boolean,
    onLoopPlaylistChange: (Boolean) -> Unit,
    onPlayWithMusic: () -> Unit,
    onPlayTimerOnly: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = VelonTokens.colors
    val tracks = remember(solo.musicTracksJson) { decodeMusicTracks(solo.musicTracksJson) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = velonDialogShape(),
        containerColor = velonDialogContainerColor(),
        icon = {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = c.primary,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(
                text = "Play music for ${solo.name}?",
                color = c.onSurface,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (tracks.size == 1) {
                        "1 saved song: ${tracks.first().name}"
                    } else {
                        "${tracks.size} saved songs ready to play from your phone."
                    },
                    color = c.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = VelonTokens.radii.innerShape,
                    color = c.background,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLoopPlaylistChange(!loopPlaylist) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Repeat,
                                contentDescription = null,
                                tint = if (loopPlaylist) c.primary else c.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Loop playlist",
                                color = c.onSurface,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        Switch(
                            checked = loopPlaylist,
                            onCheckedChange = onLoopPlaylistChange,
                            colors = velonSwitchColors(),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onPlayWithMusic,
                shape = VelonTokens.components.button.shape,
                colors = velonPrimaryButtonColors(),
            ) { Text("Play music") }
        },
        dismissButton = {
            TextButton(onClick = onPlayTimerOnly) {
                Text("No, Just Timer", color = c.onSurfaceVariant)
            }
        },
    )
}
