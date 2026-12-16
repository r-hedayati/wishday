package app.birthdaycalendar.sync

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoDownloadTest {
    @Test fun `Facebook photo servers over https are allowed`() {
        assertTrue(isFacebookPhotoUrl("https://scontent-yyz1-1.xx.fbcdn.net/v/t39.30808-1/123_n.jpg?stp=c0.0.60.60&oh=abc"))
        assertTrue(isFacebookPhotoUrl("https://fbcdn.net/p.jpg"))
    }

    @Test fun `anything else is refused`() {
        assertFalse(isFacebookPhotoUrl("http://scontent.xx.fbcdn.net/p.jpg")) // not https
        assertFalse(isFacebookPhotoUrl("https://fbcdn.net.evil.example/p.jpg"))
        assertFalse(isFacebookPhotoUrl("https://evilfbcdn.net/p.jpg"))
        assertFalse(isFacebookPhotoUrl("https://192.168.1.1/p.jpg"))
        assertFalse(isFacebookPhotoUrl("file:///data/data/app.birthdaycalendar/files/friends.json"))
        assertFalse(isFacebookPhotoUrl("not a url"))
    }
}
