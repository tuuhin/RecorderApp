package com.eva.feature_recordings.search.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eva.feature_recordings.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EmptySearchResultsContainer(modifier: Modifier = Modifier) {

    val shape = MaterialShapes.Ghostish.toShape()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(size = dimensionResource(R.dimen.empty_list_icon_size)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        clip = true
                        this.shape = shape
                        rotationZ = 90f
                    }
                    .background(color = MaterialTheme.colorScheme.tertiaryContainer),
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_play_items_empty),
                contentDescription = stringResource(R.string.no_search_results),
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier
                    .matchParentSize()
                    .padding(32.dp),
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.no_search_results),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
