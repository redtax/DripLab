package com.driplab.app.core.photo

import org.junit.Assert.assertEquals
import org.junit.Test

class NotePhotoUtilsTest {

    @Test
    fun parseFallsBackToLegacyPhotoPath() {
        assertEquals(listOf("/a.jpg"), NotePhotoUtils.parsePhotoPaths("/a.jpg", ""))
        assertEquals(emptyList<String>(), NotePhotoUtils.parsePhotoPaths("", ""))
    }

    @Test
    fun parseEncodesAndDeduplicates() {
        val encoded = NotePhotoUtils.encodePhotoPaths(listOf("/a.jpg", "/b.jpg", "/a.jpg", ""))
        assertEquals("/a.jpg\n/b.jpg", encoded)
        val parsed = NotePhotoUtils.parsePhotoPaths("/a.jpg", encoded)
        assertEquals(listOf("/a.jpg", "/b.jpg"), parsed)
        assertEquals("/a.jpg", NotePhotoUtils.primaryPhotoPath(parsed))
    }

    @Test
    fun legacyPhotoPathIsPrependedWhenMissingInList() {
        val parsed = NotePhotoUtils.parsePhotoPaths("/legacy.jpg", "/new.jpg")
        assertEquals(listOf("/legacy.jpg", "/new.jpg"), parsed)
    }

    @Test
    fun maxPhotosIsFive() {
        assertEquals(5, NotePhotoUtils.MAX_PHOTOS)
    }
}
