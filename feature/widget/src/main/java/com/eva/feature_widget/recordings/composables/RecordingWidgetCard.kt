package com.eva.feature_widget.recordings.composables

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceComposable
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.layout.wrapContentHeight
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.eva.feature_widget.R
import com.eva.foundation.time.LocalTimeFormats
import com.eva.recordings.domain.models.RecordedVoiceModel
import kotlinx.datetime.format

@GlanceComposable
@Composable
internal fun RecordingWidgetCard(
	model: RecordedVoiceModel,
	modifier: GlanceModifier = GlanceModifier,
) {

	val context = LocalContext.current

	val fileSize = remember(model.sizeInBytes) {
		Formatter.formatShortFileSize(context, model.sizeInBytes)
	}

	Row(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
		Box(
			modifier = GlanceModifier
				.size(28.dp)
				.cornerRadius(8.dp)
				.background(GlanceTheme.colors.primary)
				.padding(4.dp),
			contentAlignment = Alignment.Center
		) {
			Image(
				provider = ImageProvider(R.drawable.ic_widget_mic),
				contentDescription = null,
				modifier = GlanceModifier.size(24.dp),
				colorFilter = ColorFilter.tint(colorProvider = GlanceTheme.colors.onPrimary)
			)
		}
		Spacer(modifier = GlanceModifier.width(8.dp))
		Column(modifier = GlanceModifier.defaultWeight()) {
			Text(
				text = model.displayName,
				style = TextStyle(
					color = GlanceTheme.colors.onPrimaryContainer,
					fontWeight = FontWeight.Medium,
					fontSize = 14.sp,
				),
				maxLines = 1,
			)
			Row(modifier = GlanceModifier.wrapContentHeight()) {
				Text(
					text = model.durationAsLocaltime.format(LocalTimeFormats.NOTIFICATION_TIMER_TIME_FORMAT),
					style = TextStyle(
						color = GlanceTheme.colors.onPrimaryContainer,
						fontWeight = FontWeight.Normal,
						fontSize = 10.sp
					),
				)
				Spacer(modifier = GlanceModifier.width(12.dp))
				Text(
					text = fileSize,
					style = TextStyle(
						color = GlanceTheme.colors.onPrimaryContainer,
						fontWeight = FontWeight.Normal,
						fontSize = 10.sp
					),
				)
			}
		}
		if (model.isFavorite) {
			Image(
                provider = ImageProvider(R.drawable.ic_widget_star_filled),
                contentDescription = context.getString(R.string.widget_recordings_favourite_description),
                modifier = GlanceModifier.size(16.dp),
                colorFilter = ColorFilter.tint(colorProvider = GlanceTheme.colors.primary),
            )
		}
	}
}
