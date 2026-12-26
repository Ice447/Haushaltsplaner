package de.haushaltsplaner.app

import de.haushaltsplaner.app.data.backup.BackupPayload
import de.haushaltsplaner.app.data.backup.BackupSerializer
import de.haushaltsplaner.app.data.backup.CategoryBackup
import de.haushaltsplaner.app.data.backup.RemoteBackupFile
import de.haushaltsplaner.app.data.backup.TransactionBackup
import de.haushaltsplaner.app.data.backup.WebDavAutoBackupRetention
import de.haushaltsplaner.app.data.backup.WebDavPathHelper
import de.haushaltsplaner.app.data.backup.WebDavXmlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

    @Test
    fun identifiesAutoBackupFilesOnly() {
        assertTrue(WebDavAutoBackupRetention.isAutoBackupFile("haushaltsplaner-auto-2026-12-26_14-00.json"))
        assertFalse(WebDavAutoBackupRetention.isAutoBackupFile("haushaltsplaner-backup-2026-12-26_14-00.json"))
        assertFalse(WebDavAutoBackupRetention.isAutoBackupFile("other.json"))
        assertFalse(WebDavAutoBackupRetention.isAutoBackupFile("haushaltsplaner-auto-2026-12-26.txt"))
    }

    @Test
    fun retentionDeletesOldestAutoBackupsAndProtectsManualAndNewFiles() {
        val autoFiles = (1..16).map { day ->
            val name = "haushaltsplaner-auto-2026-12-%02d_10-00.json".format(day)
            RemoteBackupFile(fileName = name, href = "/dav/$name", sizeBytes = 100L, lastModified = null)
        }
        val manual = RemoteBackupFile(
            fileName = "haushaltsplaner-backup-2026-11-01_10-00.json",
            href = "/dav/manual.json",
            sizeBytes = 200L,
            lastModified = null
        )
        val foreign = RemoteBackupFile(
            fileName = "notiz.json",
            href = "/dav/notiz.json",
            sizeBytes = 50L,
            lastModified = null
        )
        val allFiles = autoFiles + manual + foreign

        val toDelete = WebDavAutoBackupRetention.filesToDelete(
            files = allFiles,
            keepCount = 14,
            newlyUploadedFileName = "haushaltsplaner-auto-2026-12-16_10-00.json"
        )
        assertEquals(
            listOf(
                "haushaltsplaner-auto-2026-12-02_10-00.json",
                "haushaltsplaner-auto-2026-12-01_10-00.json"
            ),
            toDelete.map { it.fileName }
        )

        // When newly uploaded file is not yet listed, keep 13 existing + 1 new = 14 total.
        val toDeleteNotListed = WebDavAutoBackupRetention.filesToDelete(
            files = allFiles,
            keepCount = 14,
            newlyUploadedFileName = "haushaltsplaner-auto-2026-12-17_10-00.json"
        )
        assertEquals(3, toDeleteNotListed.size)
        assertEquals("haushaltsplaner-auto-2026-12-03_10-00.json", toDeleteNotListed.first().fileName)

        // keepCount = 0 means keep all
        assertTrue(WebDavAutoBackupRetention.filesToDelete(allFiles, keepCount = 0).isEmpty())
    }

    @Test
    fun contentFingerprintIgnoresExportedAtButDetectsDataChanges() {
        val category = CategoryBackup(
            id = 1L,
            name = "Lebensmittel",
            type = "EXPENSE",
            iconKey = "shopping_cart",
            colorArgb = 0xFF10B981
        )
        val tx = TransactionBackup(
            id = 10L,
            title = "Einkauf",
            amountCents = 2500L,
            type = "EXPENSE",
            categoryId = 1L,
            dateEpochDay = 20000L,
            yearMonth = "2026-12"
        )
        val p1 = BackupPayload(
            exportedAt = "2026-12-25",
            categories = listOf(category),
            recurringRules = emptyList(),
            transactions = listOf(tx)
        )
        val p2 = p1.copy(exportedAt = "2026-12-26")
        val p3 = p1.copy(transactions = listOf(tx.copy(amountCents = 2600L)))

        assertEquals(
            BackupSerializer.contentFingerprint(p1),
            BackupSerializer.contentFingerprint(p2)
        )
        assertNotEquals(
            BackupSerializer.contentFingerprint(p1),
            BackupSerializer.contentFingerprint(p3)
        )
    }
}
