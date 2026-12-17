package com.eva.player_shared.composables

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_player_core.R

@Composable
fun AudioFileNotFoundBox(
    onNavigateToList: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.defaultMinSize(minWidth = 200.dp, minHeight = 260.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_music_file),
            contentDescription = stringResource(id = R.string.music_file_not_found_title),
            colorFilter = ColorFilter.tint(color = MaterialTheme.colorScheme.primary),
            modifier = Modifier.sizeIn(minWidth = 280.dp, minHeight = 280.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(id = R.string.music_file_not_found_title),
            style = MaterialTheme.typography.titleLargeEmphasized,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(id = R.string.music_file_not_found_desc),
            style = MaterialTheme.typography.bodyLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onNavigateToList,
            shapes = ButtonDefaults.shapes(
                shape = ButtonDefaults.shape,
                pressedShape = ButtonDefaults.mediumPressedShape,
            ),
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, false),
        ) {
            Text(
                text = stringResource(R.string.move_back_to_list),
                style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun AudioFileNotFoundBoxPreview() = RecorderAppTheme {
    Surface {
        AudioFileNotFoundBox(
            onNavigateToList = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}
