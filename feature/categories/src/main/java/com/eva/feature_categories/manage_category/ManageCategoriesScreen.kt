package com.eva.feature_categories.manage_category

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import com.eva.categories.domain.models.RecordingCategoryModel
import com.eva.feature_categories.CategoriesPreviewFakes
import com.eva.feature_categories.composable.CategoriesCardList
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.utils.LocalSnackBarProvider
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import com.eva.designsystem.R as UiR
import com.eva.feature_categories.R

@Composable
internal fun ManageCategoriesScreen(
    isLoaded: Boolean,
    categories: ImmutableList<RecordingCategoryModel>,
    onScreenEvent: (ManageCategoriesEvent) -> Unit,
    modifier: Modifier = Modifier,
    navigation: @Composable () -> Unit = {},
    onNavigateToCreateCategory: () -> Unit = {},
    onNavigateToEditCategory: (RecordingCategoryModel) -> Unit = {},
) {
    val layoutDirection = LocalLayoutDirection.current
    val snackBarProvider = LocalSnackBarProvider.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        topBar = {
            MediumTopAppBar(
                title = { Text(text = stringResource(id = R.string.manage_categories_top_bar_title)) },
                actions = {
                    TextButton(
                        onClick = onNavigateToCreateCategory,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.sharedBoundsWrapper(key = SharedElementTransitionKeys.categoryCardSharedBoundsTransition()),
                    ) {
                        Text(text = stringResource(UiR.string.menu_option_create))
                    }
                },
                navigationIcon = navigation,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackBarProvider) },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { scPadding ->
        CategoriesCardList(
            isLoaded = isLoaded,
            categories = categories,
            onDelete = { onScreenEvent(ManageCategoriesEvent.OnDeleteCategory(it)) },
            onEdit = { onNavigateToEditCategory(it) },
            contentPadding = PaddingValues(
                start = dimensionResource(id = UiR.dimen.sc_padding) + scPadding.calculateStartPadding(layoutDirection),
                end = dimensionResource(id = UiR.dimen.sc_padding) + scPadding.calculateEndPadding(layoutDirection),
                top = dimensionResource(id = UiR.dimen.sc_padding_secondary) + scPadding.calculateTopPadding(),
                bottom = dimensionResource(id = UiR.dimen.sc_padding_secondary) + scPadding.calculateBottomPadding(),
            ),
            modifier = Modifier.fillMaxSize(),
        )
    }
}

class RecordingsCategoriesPreviewParams :
    CollectionPreviewParameterProvider<List<RecordingCategoryModel>>(
        listOf(
            persistentListOf(),
            CategoriesPreviewFakes.FAKE_RECORDING_CATEGORIES,
        ),
    )

@PreviewLightDark
@Composable
private fun ManageCategoriesScreenPreview(
    @PreviewParameter(RecordingsCategoriesPreviewParams::class)
    categories: ImmutableList<RecordingCategoryModel>,
) = RecorderAppTheme {
    ManageCategoriesScreen(
        isLoaded = true,
        categories = categories,
        onScreenEvent = {},
        navigation = {
            Icon(
                imageVector = Icons.AutoMirrored.Default.ArrowBack,
                contentDescription = stringResource(UiR.string.back_arrow),
            )
        },
    )
}
