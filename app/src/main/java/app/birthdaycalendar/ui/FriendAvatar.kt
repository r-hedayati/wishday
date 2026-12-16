package app.birthdaycalendar.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Provided by the app from AppData.photoVersion; a change makes every avatar reload its file. */
val LocalPhotoVersion = compositionLocalOf { 0 }

/** A round Friend Photo, or the Friend's initials when there is no photo. */
@Composable
fun FriendAvatar(name: String, photo: File?, size: Dp = 48.dp) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, photo?.path, LocalPhotoVersion.current) {
        value = photo?.let { withContext(Dispatchers.IO) { BitmapFactory.decodeFile(it.path)?.asImageBitmap() } }
    }
    val shape = Modifier.size(size).clip(CircleShape)
    val image = bitmap
    if (image != null) {
        Image(image, contentDescription = null, modifier = shape, contentScale = ContentScale.Crop)
    } else {
        Box(shape.background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
            Text(
                initials(name),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontFamily = Bricolage,
                fontWeight = FontWeight.SemiBold,
                fontSize = (size.value * 0.36f).sp,
            )
        }
    }
}

private fun initials(name: String): String =
    name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
