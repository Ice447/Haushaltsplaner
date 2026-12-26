package de.haushaltsplaner.app

import de.haushaltsplaner.app.data.backup.WebDavPathHelper
import de.haushaltsplaner.app.data.backup.WebDavXmlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WebDavClientTest {

    @Test
    fun normalizesBaseUrlAndBuildsFolderAndFileUrls() {
        val base = WebDavPathHelper.normalizeBaseUrl("  https://cloud.example.com/remote.php/dav/spaces/abc-123  ")
        assertEquals("https://cloud.example.com/remote.php/dav/spaces/abc-123/", base)

        val folder = WebDavPathHelper.buildTargetFolderUrl(base, "/Mein Ordner/Backups/")
        assertEquals(
            "https://cloud.example.com/remote.php/dav/spaces/abc-123/Mein%20Ordner/Backups/",
            folder
        )

        val fileUrl = WebDavPathHelper.buildFileUrl(base, "Haushaltsplaner", "haushaltsplaner-backup-2026-12-26.json")
        assertEquals(
            "https://cloud.example.com/remote.php/dav/spaces/abc-123/Haushaltsplaner/haushaltsplaner-backup-2026-12-26.json",
            fileUrl
        )
    }

    @Test
    fun parsesOpenCloudPropfindXmlAndFiltersJsonOnly() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <d:multistatus xmlns:d="DAV:">
              <d:response>
                <d:href>/remote.php/dav/spaces/abc/Haushaltsplaner/</d:href>
                <d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype></d:prop></d:propstat>
              </d:response>
              <d:response>
                <d:href>/remote.php/dav/spaces/abc/Haushaltsplaner/haushaltsplaner-backup-2026-12-01.json</d:href>
                <d:propstat><d:prop>
                  <d:getlastmodified>Tue, 01 Dec 2026 10:00:00 GMT</d:getlastmodified>
                  <d:getcontentlength>4096</d:getcontentlength>
                </d:prop></d:propstat>
              </d:response>
              <d:response>
                <d:href>/remote.php/dav/spaces/abc/Haushaltsplaner/notizen.txt</d:href>
                <d:propstat><d:prop><d:getcontentlength>128</d:getcontentlength></d:prop></d:propstat>
              </d:response>
              <d:response>
                <d:href>/remote.php/dav/spaces/abc/Haushaltsplaner/haushaltsplaner-backup-2026-12-26.json</d:href>
                <d:propstat><d:prop>
                  <d:getlastmodified>Sat, 26 Dec 2026 10:00:00 GMT</d:getlastmodified>
                  <d:getcontentlength>8192</d:getcontentlength>
                </d:prop></d:propstat>
              </d:response>
            </d:multistatus>
        """.trimIndent()

        val files = WebDavXmlParser.parsePropfindResponse(xml)
        assertEquals(2, files.size)
        assertEquals("haushaltsplaner-backup-2026-12-26.json", files[0].fileName)
        assertEquals(8192L, files[0].sizeBytes)
        assertEquals("haushaltsplaner-backup-2026-12-01.json", files[1].fileName)
    }

    @Test
    fun parsesNextcloudUppercaseNamespaceAndEncodedNames() {
        val xml = """
            <D:multistatus xmlns:D="DAV:">
              <D:response>
                <D:href>/dav/files/user/Backups/Mein%20Backup.json</D:href>
                <D:propstat><D:prop>
                  <D:getcontentlength>2048</D:getcontentlength>
                </D:prop></D:propstat>
              </D:response>
            </D:multistatus>
        """.trimIndent()

        val files = WebDavXmlParser.parsePropfindResponse(xml)
        assertEquals(1, files.size)
        assertEquals("Mein Backup.json", files[0].fileName)
        assertEquals(2048L, files[0].sizeBytes)
        assertTrue(files[0].lastModified == null)
    }
}
